package com.android.tv.menu;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import android.content.Context;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.widget.ImageView;
import com.android.tv.R;
import com.android.tv.data.api.Channel;
import com.android.tv.data.api.Program;
import com.android.tv.util.images.ImageLoader.ImageLoaderCallback;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;

/** Tests for {@link ChannelCardImage}. */
public class ChannelCardImageTest {
    private final Context mContext = mock(Context.class);
    private final ImageView mView = mock(ImageView.class);
    private final Channel mChannel = mock(Channel.class);
    private final Program mProgram = mock(Program.class);
    private final Bitmap mLogo = mock(Bitmap.class);
    private final Bitmap mPoster = mock(Bitmap.class);
    private final ChannelCardImage mImage = new ChannelCardImage(mContext, mView, 142, 80);

    @Before
    public void setUp() {
        when(mContext.getResources()).thenReturn(mock(Resources.class));
        when(mProgram.getPosterArtUri()).thenReturn("poster");
    }

    @Test
    public void noPoster_showsWholeLogo() {
        mImage.update(mChannel, null);
        logoCallback(mChannel).onBitmapLoaded(mImage, mLogo);
        verify(mView).setImageBitmap(mLogo);
        verify(mView).setScaleType(ImageView.ScaleType.FIT_CENTER);
    }

    @Test
    public void noLogo_keepsDefault() {
        mImage.update(mChannel, null);
        logoCallback(mChannel).onBitmapLoaded(mImage, null);
        verify(mView).setImageResource(R.drawable.ic_recent_thumbnail_default);
        verify(mView, never()).setImageBitmap(any());
    }

    @Test
    public void lateLogo_doesNotReplacePoster() {
        mImage.update(mChannel, mProgram);
        posterCallback().onBitmapLoaded(mImage, mPoster);
        logoCallback(mChannel).onBitmapLoaded(mImage, mLogo);
        verify(mView).setImageBitmap(mPoster);
        verify(mView, never()).setImageBitmap(mLogo);
    }

    @Test
    public void failedPoster_showsLogo() {
        mImage.update(mChannel, mProgram);
        posterCallback().onBitmapLoaded(mImage, null);
        logoCallback(mChannel).onBitmapLoaded(mImage, mLogo);
        verify(mView).setImageBitmap(mLogo);
    }

    @Test
    public void recycledCard_ignoresLogoOfPreviousChannel() {
        Channel next = mock(Channel.class);
        mImage.update(mChannel, null);
        mImage.update(next, null);
        logoCallback(mChannel).onBitmapLoaded(mImage, mLogo);
        verify(mView, never()).setImageBitmap(mLogo);
        verify(mView, times(2)).setImageResource(R.drawable.ic_recent_thumbnail_default);
    }

    @Test
    public void sameChannel_loadsOnce() {
        mImage.update(mChannel, null);
        mImage.update(mChannel, null);
        logoCallback(mChannel);
    }

    @SuppressWarnings("unchecked")
    private ImageLoaderCallback<ChannelCardImage> logoCallback(Channel channel) {
        ArgumentCaptor<ImageLoaderCallback> captor =
                ArgumentCaptor.forClass(ImageLoaderCallback.class);
        verify(channel)
                .loadBitmap(
                        any(),
                        eq(Channel.LOAD_IMAGE_TYPE_CHANNEL_LOGO),
                        anyInt(),
                        anyInt(),
                        captor.capture());
        return captor.getValue();
    }

    @SuppressWarnings("unchecked")
    private ImageLoaderCallback<ChannelCardImage> posterCallback() {
        ArgumentCaptor<ImageLoaderCallback> captor =
                ArgumentCaptor.forClass(ImageLoaderCallback.class);
        verify(mProgram).loadPosterArt(any(), anyInt(), anyInt(), captor.capture());
        return captor.getValue();
    }
}
