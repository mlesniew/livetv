package com.android.tv.data.internet;

import androidx.annotation.Nullable;
import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** The downloaded programmes of the user's channels, as they are kept on the device. */
final class InternetEpgFile {
    private static final int VERSION = 1;

    /** The version of the source file, or null when the server did not give any. */
    @Nullable final String etag;
    /** The normalized names of all channels that were looked for, also those not found. */
    final Set<String> names;

    final Map<String, List<EpgEntry>> entries;

    InternetEpgFile(
            @Nullable String etag, Set<String> names, Map<String, List<EpgEntry>> entries) {
        this.etag = etag;
        this.names = names;
        this.entries = entries;
    }

    void write(OutputStream stream) throws IOException {
        DataOutputStream out = new DataOutputStream(new BufferedOutputStream(stream));
        out.writeInt(VERSION);
        writeText(out, etag);
        out.writeInt(names.size());
        for (String name : names) {
            writeText(out, name);
        }
        out.writeInt(entries.size());
        for (Map.Entry<String, List<EpgEntry>> channel : entries.entrySet()) {
            writeText(out, channel.getKey());
            out.writeInt(channel.getValue().size());
            for (EpgEntry entry : channel.getValue()) {
                out.writeLong(entry.startMillis);
                out.writeLong(entry.endMillis);
                writeText(out, entry.title);
                writeText(out, entry.episodeTitle);
                writeText(out, entry.description);
                writeText(out, entry.genres);
            }
        }
        out.flush();
    }

    static InternetEpgFile read(InputStream stream) throws IOException {
        DataInputStream in = new DataInputStream(new BufferedInputStream(stream));
        if (in.readInt() != VERSION) {
            throw new IOException("Unknown version");
        }
        String etag = readText(in);
        Set<String> names = new HashSet<>();
        for (int i = in.readInt(); i > 0; i--) {
            names.add(readText(in));
        }
        Map<String, List<EpgEntry>> entries = new HashMap<>();
        for (int i = in.readInt(); i > 0; i--) {
            String name = readText(in);
            List<EpgEntry> channel = new ArrayList<>();
            for (int j = in.readInt(); j > 0; j--) {
                channel.add(
                        new EpgEntry(
                                in.readLong(),
                                in.readLong(),
                                readText(in),
                                readText(in),
                                readText(in),
                                readText(in)));
            }
            entries.put(name, channel);
        }
        return new InternetEpgFile(etag, names, entries);
    }

    // writeUTF has a limit of 64 KB, which one long description could exceed.
    private static void writeText(DataOutputStream out, @Nullable String text)
            throws IOException {
        if (text == null) {
            out.writeInt(-1);
            return;
        }
        byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
        out.writeInt(bytes.length);
        out.write(bytes);
    }

    @Nullable
    private static String readText(DataInputStream in) throws IOException {
        int length = in.readInt();
        if (length < 0) {
            return null;
        }
        byte[] bytes = new byte[length];
        in.readFully(bytes);
        return new String(bytes, StandardCharsets.UTF_8);
    }
}
