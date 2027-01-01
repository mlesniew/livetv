package com.android.tv.data.internet;

import androidx.annotation.Nullable;
import java.io.IOException;
import java.io.InputStream;
import java.io.StringReader;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.parsers.SAXParserFactory;
import org.xml.sax.Attributes;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;
import org.xml.sax.helpers.DefaultHandler;

/** Reads the programmes of chosen channels from an XMLTV file, without keeping the rest. */
final class XmltvReader extends DefaultHandler {
    /** The source puts a text about itself in place of a missing description. */
    private static final String ADVERT = "EPG.OVH";

    private static final Pattern EPISODE =
            Pattern.compile("(?:S0*(\\d+))?\\s*(?:E?0*(\\d+))?.*", Pattern.DOTALL);
    private static final Pattern NUMBER_IN_TITLE =
            Pattern.compile("(?<![\\p{L}\\d])odc\\.\\s*\\d", Pattern.CASE_INSENSITIVE);

    private final Set<String> mNames;
    private final long mEndsAfterMillis;
    private final SimpleDateFormat mTimeFormat =
            new SimpleDateFormat("yyyyMMddHHmmss Z", Locale.ROOT);
    private final Map<String, Set<String>> mNamesOfChannels = new HashMap<>();
    private final Map<String, List<EpgEntry>> mEntriesOfChannels = new HashMap<>();

    /** The text of the current element, or null when it is not needed. */
    @Nullable private StringBuilder mText;

    @Nullable private String mChannelId;
    private final Set<String> mChannelNames = new HashSet<>();
    private boolean mInProgramme;
    private long mStartMillis;
    private long mEndMillis;
    private String mTitle;
    private String mEpisodeTitle;
    private String mDescription;
    private String mEpisode;
    private String mGenres;

    private XmltvReader(Set<String> names, long endsAfterMillis) {
        mNames = names;
        mEndsAfterMillis = endsAfterMillis;
    }

    /**
     * Returns the programmes that end after {@code endsAfterMillis}, by normalized channel name.
     * They are sorted and do not overlap.
     */
    static Map<String, List<EpgEntry>> read(
            InputStream xml, Set<String> names, long endsAfterMillis) throws IOException {
        XmltvReader reader = new XmltvReader(names, endsAfterMillis);
        try {
            SAXParserFactory.newInstance().newSAXParser().parse(xml, reader);
        } catch (SAXException | ParserConfigurationException e) {
            throw new IOException("Cannot read XMLTV", e);
        }
        return reader.getResult();
    }

    private Map<String, List<EpgEntry>> getResult() {
        Map<String, List<EpgEntry>> result = new HashMap<>();
        for (Map.Entry<String, List<EpgEntry>> channel : mEntriesOfChannels.entrySet()) {
            List<EpgEntry> entries = withoutOverlaps(channel.getValue());
            for (String name : mNamesOfChannels.get(channel.getKey())) {
                List<EpgEntry> other = result.get(name);
                if (other == null || other.size() < entries.size()) {
                    result.put(name, entries);
                }
            }
        }
        return result;
    }

    private static List<EpgEntry> withoutOverlaps(List<EpgEntry> entries) {
        Collections.sort(entries, (a, b) -> Long.compare(a.startMillis, b.startMillis));
        List<EpgEntry> result = new ArrayList<>();
        for (EpgEntry entry : entries) {
            int last = result.size() - 1;
            if (last >= 0 && result.get(last).endMillis > entry.startMillis) {
                if (result.get(last).startMillis == entry.startMillis) {
                    continue;
                }
                result.set(last, result.get(last).endingAt(entry.startMillis));
            }
            result.add(entry);
        }
        return result;
    }

    @Override
    public InputSource resolveEntity(String publicId, String systemId) {
        // Never load anything that the file points to.
        return new InputSource(new StringReader(""));
    }

    @Override
    public void startElement(String uri, String localName, String name, Attributes attributes) {
        mText = null;
        switch (name) {
            case "channel":
                mChannelId = attributes.getValue("id");
                mChannelNames.clear();
                if (mChannelId != null) {
                    addChannelName(mChannelId.replaceAll("\\.pl$", ""));
                }
                break;
            case "programme":
                startProgramme(attributes);
                break;
            case "display-name":
                mText = new StringBuilder();
                break;
            case "title":
            case "sub-title":
            case "desc":
            case "category":
            case "episode-num":
                if (mInProgramme) {
                    mText = new StringBuilder();
                }
                break;
            default:
                break;
        }
    }

    private void startProgramme(Attributes attributes) {
        mInProgramme = false;
        mChannelId = attributes.getValue("channel");
        String start = attributes.getValue("start");
        String stop = attributes.getValue("stop");
        if (!mNamesOfChannels.containsKey(mChannelId) || start == null || stop == null) {
            return;
        }
        try {
            mStartMillis = mTimeFormat.parse(start).getTime();
            mEndMillis = mTimeFormat.parse(stop).getTime();
        } catch (ParseException e) {
            return;
        }
        mInProgramme = mEndMillis > mStartMillis && mEndMillis > mEndsAfterMillis;
        mTitle = null;
        mEpisodeTitle = null;
        mDescription = null;
        mEpisode = null;
        mGenres = null;
    }

    @Override
    public void characters(char[] characters, int start, int length) {
        if (mText != null) {
            mText.append(characters, start, length);
        }
    }

    @Override
    public void endElement(String uri, String localName, String name) {
        String text = mText == null ? "" : mText.toString().trim();
        mText = null;
        if (name.equals("channel")) {
            if (!mChannelNames.isEmpty()) {
                mNamesOfChannels.put(mChannelId, new HashSet<>(mChannelNames));
            }
        } else if (name.equals("display-name")) {
            addChannelName(text);
        } else if (mInProgramme && name.equals("programme")) {
            endProgramme();
        } else if (mInProgramme && !text.isEmpty()) {
            setProperty(name, text);
        }
    }

    private void addChannelName(String name) {
        String normalized = ChannelName.normalize(name);
        if (mNames.contains(normalized)) {
            mChannelNames.add(normalized);
        }
    }

    private void setProperty(String name, String text) {
        switch (name) {
            case "title":
                mTitle = mTitle == null ? text : mTitle;
                break;
            case "sub-title":
                mEpisodeTitle = mEpisodeTitle == null ? text : mEpisodeTitle;
                break;
            case "desc":
                if (mDescription == null && !text.startsWith(ADVERT)) {
                    mDescription = text;
                }
                break;
            case "category":
                mGenres = mGenres == null ? GenreMapper.toCanonical(text) : mGenres;
                break;
            case "episode-num":
                mEpisode = mEpisode == null ? text : mEpisode;
                break;
            default:
                break;
        }
    }

    private void endProgramme() {
        mInProgramme = false;
        if (mTitle == null) {
            return;
        }
        List<EpgEntry> entries = mEntriesOfChannels.get(mChannelId);
        if (entries == null) {
            entries = new ArrayList<>();
            mEntriesOfChannels.put(mChannelId, entries);
        }
        entries.add(
                new EpgEntry(
                        mStartMillis,
                        mEndMillis,
                        addEpisode(mTitle, mEpisode),
                        mTitle.equals(mEpisodeTitle) ? null : mEpisodeTitle,
                        mDescription,
                        mGenres));
    }

    /** Writes the numbers as the tuner does, because the IMDb ratings look for them there. */
    private static String addEpisode(String title, @Nullable String episode) {
        if (episode == null || NUMBER_IN_TITLE.matcher(title).find()) {
            return title;
        }
        Matcher matcher = EPISODE.matcher(episode);
        if (!matcher.matches()) {
            return title;
        }
        return title
                + (matcher.group(1) == null ? "" : ", s. " + matcher.group(1))
                + (matcher.group(2) == null ? "" : ", odc. " + matcher.group(2));
    }
}
