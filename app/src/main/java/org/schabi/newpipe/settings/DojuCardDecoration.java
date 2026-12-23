package org.schabi.newpipe.settings;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.preference.PreferenceCategory;
import androidx.preference.PreferenceGroupAdapter;
import androidx.recyclerview.widget.RecyclerView;

import org.schabi.newpipe.util.ThemeHelper;

/** DOJU: draws every settings row as its own rounded card; headers stay plain. */
final class DojuCardDecoration extends RecyclerView.ItemDecoration {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float density;

    DojuCardDecoration(@NonNull final Context context) {
        density = context.getResources().getDisplayMetrics().density;
        paint.setColor(ThemeHelper.isLightThemeSelected(context) ? 0x0D000000 : 0x14FFFFFF);
    }

    private boolean isCard(final RecyclerView parent, final View child) {
        final int position = parent.getChildAdapterPosition(child);
        if (position == RecyclerView.NO_POSITION
                || !(parent.getAdapter() instanceof PreferenceGroupAdapter)) {
            return false;
        }
        return !(((PreferenceGroupAdapter) parent.getAdapter()).getItem(position)
                instanceof PreferenceCategory);
    }

    @Override
    public void getItemOffsets(@NonNull final Rect outRect, @NonNull final View view,
                               @NonNull final RecyclerView parent,
                               @NonNull final RecyclerView.State state) {
        if (isCard(parent, view)) {
            final int side = Math.round(12 * density);
            outRect.set(side, Math.round(4 * density), side, Math.round(4 * density));
        }
    }

    @Override
    public void onDraw(@NonNull final Canvas canvas, @NonNull final RecyclerView parent,
                       @NonNull final RecyclerView.State state) {
        final float radius = 16 * density;
        for (int i = 0; i < parent.getChildCount(); i++) {
            final View child = parent.getChildAt(i);
            if (isCard(parent, child)) {
                canvas.drawRoundRect(child.getLeft(), child.getTop(), child.getRight(),
                        child.getBottom(), radius, radius, paint);
            }
        }
    }
}
