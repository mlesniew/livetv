package com.android.tv.ui.sidepanel;

import com.android.tv.R;
import com.android.tv.data.internet.InternetEpg;
import java.util.ArrayList;
import java.util.List;

/** Chooses where the programmes in the guide come from. */
public class GuideSourceFragment extends SideFragment {
    private static final String TRACKER_LABEL = "guide source";

    @Override
    protected String getTitle() {
        return getString(R.string.settings_guide_source);
    }

    @Override
    public String getTrackerLabel() {
        return TRACKER_LABEL;
    }

    @Override
    protected List<Item> getItemList() {
        List<Item> items = new ArrayList<>();
        items.add(createItem(R.string.guide_source_tuner, false));
        items.add(createItem(R.string.guide_source_internet, true));
        return items;
    }

    private Item createItem(int label, boolean internet) {
        return new RadioButtonItem(getString(label)) {
            @Override
            protected void onUpdate() {
                super.onUpdate();
                setChecked(InternetEpg.getInstance(getContext()).isEnabled() == internet);
            }

            @Override
            protected void onSelected() {
                super.onSelected();
                InternetEpg.getInstance(getContext()).setEnabled(internet);
                notifyDataSetChanged();
            }
        };
    }
}
