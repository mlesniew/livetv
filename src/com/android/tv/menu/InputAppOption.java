package com.android.tv.menu;

import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import androidx.annotation.Nullable;
import com.android.tv.data.api.Channel;
import com.android.tv.util.TvInputManagerHelper;

/** The option that opens the app which provides the current channel. */
final class InputAppOption {
    private InputAppOption() {}

    /** Returns whether {@code channel} has an app to open. */
    static boolean isAvailable(
            Context context, TvInputManagerHelper inputManager, @Nullable Channel channel) {
        return channel != null
                && channel.getAppLinkType(context) != Channel.APP_LINK_TYPE_NONE
                // Sometimes applicationInfo can be null. b/28932537
                && inputManager.getTvInputAppInfo(channel.getInputId()) != null;
    }

    /** Returns the link text of {@code channel}, or the name of its app. */
    static String getDescription(
            Context context, TvInputManagerHelper inputManager, Channel channel) {
        if (channel.getAppLinkType(context) == Channel.APP_LINK_TYPE_CHANNEL) {
            return channel.getAppLinkText();
        }
        String inputId = channel.getInputId();
        CharSequence label = inputManager.getTvInputApplicationLabel(inputId);
        if (label == null) {
            ApplicationInfo appInfo = inputManager.getTvInputAppInfo(inputId);
            label = context.getPackageManager().getApplicationLabel(appInfo);
            inputManager.setTvInputApplicationLabel(inputId, label);
        }
        return label.toString();
    }

    /** Returns the intent that opens the app, or null if there is none. */
    @Nullable
    static Intent getIntent(Context context, @Nullable Channel channel) {
        return channel == null ? null : channel.getAppLinkIntent(context);
    }
}
