package org.schabi.newpipe.views;

import android.content.Context;
import android.util.AttributeSet;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * Measures the video area with an unbounded height, as the AppBarLayout around it did before.
 * Without this the player's match_parent views stretch the video over the whole screen.
 */
public class DojuWrapHeightLayout extends FrameLayout {
    public DojuWrapHeightLayout(@NonNull final Context context,
                                @Nullable final AttributeSet attrs) {
        super(context, attrs);
    }

    @Override
    protected void onMeasure(final int widthMeasureSpec, final int heightMeasureSpec) {
        super.onMeasure(widthMeasureSpec,
                MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
    }
}
