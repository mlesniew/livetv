package com.android.tv.menu;

import android.content.Context;
import android.graphics.Bitmap;
import android.widget.ImageView;
import androidx.annotation.Nullable;
import com.android.tv.R;
import com.android.tv.data.api.Channel;
import com.android.tv.data.api.Program;
import com.android.tv.util.images.ImageLoader.ImageLoaderCallback;
import java.util.Objects;

/**
 * Chooses the image of a channel card: the poster art of the program, else the channel logo, else
 * the default thumbnail.
 */
class ChannelCardImage {
    private final Context mContext;
    private final ImageView mView;
    private final int mWidth;
    private final int mHeight;

    private Channel mChannel;
    private String mPosterArtUri;
    private boolean mPosterArtShown;
    // Tells the callbacks of the current images from those of a previous channel or program.
    private int mGeneration;

    ChannelCardImage(Context context, ImageView view, int width, int height) {
        mContext = context;
        mView = view;
        mWidth = width;
        mHeight = height;
    }

    /** Shows the image for {@code channel}. A null {@code program} means no poster art. */
    void update(Channel channel, @Nullable Program program) {
        String posterArtUri = program == null ? null : program.getPosterArtUri();
        if (channel.equals(mChannel) && Objects.equals(posterArtUri, mPosterArtUri)) {
            return;
        }
        mChannel = channel;
        mPosterArtUri = posterArtUri;
        mPosterArtShown = false;
        mGeneration++;

        setStyle(ImageView.ScaleType.CENTER_CROP, 0, 0, 0);
        mView.setForeground(null);
        mView.setImageResource(R.drawable.ic_recent_thumbnail_default);
        // The logo stays if the poster art fails to load.
        channel.loadBitmap(
                mContext,
                Channel.LOAD_IMAGE_TYPE_CHANNEL_LOGO,
                mWidth,
                mHeight,
                new Callback(this, false));
        if (posterArtUri != null) {
            program.loadPosterArt(mContext, mWidth, mHeight, new Callback(this, true));
        }
    }

    private void onLoaded(Bitmap bitmap, boolean isPosterArt) {
        if (isPosterArt) {
            mPosterArtShown = true;
            setStyle(ImageView.ScaleType.CENTER_CROP, 0, 0, 0);
            mView.setForeground(mContext.getDrawable(R.drawable.card_image_gradient));
        } else if (mPosterArtShown) {
            return;
        } else {
            setStyle(
                    ImageView.ScaleType.FIT_CENTER,
                    getDimension(R.dimen.channel_card_logo_padding_horizontal),
                    getDimension(R.dimen.channel_card_logo_padding_top),
                    getDimension(R.dimen.channel_card_logo_padding_bottom));
        }
        mView.setImageBitmap(bitmap);
    }

    private int getDimension(int resId) {
        return mContext.getResources().getDimensionPixelSize(resId);
    }

    private void setStyle(ImageView.ScaleType scaleType, int horizontal, int top, int bottom) {
        mView.setScaleType(scaleType);
        mView.setPadding(horizontal, top, horizontal, bottom);
    }

    private static class Callback extends ImageLoaderCallback<ChannelCardImage> {
        private final int mCallbackGeneration;
        private final boolean mIsPosterArt;

        Callback(ChannelCardImage image, boolean isPosterArt) {
            super(image);
            mCallbackGeneration = image.mGeneration;
            mIsPosterArt = isPosterArt;
        }

        @Override
        public void onBitmapLoaded(ChannelCardImage image, @Nullable Bitmap bitmap) {
            if (bitmap != null && mCallbackGeneration == image.mGeneration) {
                image.onLoaded(bitmap, mIsPosterArt);
            }
        }
    }
}
