package org.schabi.newpipe.player.ui;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import org.schabi.newpipe.R;
import org.schabi.newpipe.util.ThemeHelper;

import java.util.List;

/**
 * DOJU: YouTube-style bottom sheet for the player settings. It lives in its own
 * window, so it works the same in portrait and fullscreen and stays open until
 * the user closes it. Sub pages replace the content of the same sheet.
 */
final class DojuPlayerSheet {

    static final class Row {
        private final int icon;
        private final String label;
        private final String value;
        private final boolean checked;
        private final boolean chevron;
        private final Runnable action;

        private Row(final int icon, final String label, final String value,
                    final boolean checked, final boolean chevron, final Runnable action) {
            this.icon = icon;
            this.label = label;
            this.value = value;
            this.checked = checked;
            this.chevron = chevron;
            this.action = action;
        }

        static Row page(@DrawableRes final int icon, final String label,
                        @Nullable final String value, final Runnable action) {
            return new Row(icon, label, value, false, true, action);
        }

        static Row action(@DrawableRes final int icon, final String label,
                          final Runnable action) {
            return new Row(icon, label, null, false, false, action);
        }

        static Row choice(final String label, final boolean checked, final Runnable action) {
            return new Row(0, label, null, checked, false, action);
        }
    }

    private final Activity activity;
    private final Dialog dialog;
    private final LinearLayout content;
    private final ScrollView scroll;
    private final int textColor;
    private final int subColor;

    DojuPlayerSheet(@NonNull final Activity activity) {
        this.activity = activity;
        final boolean light = ThemeHelper.isLightThemeSelected(activity);
        textColor = light ? 0xFF0F0F0F : 0xFFF1F1F1;
        subColor = light ? 0xFF606060 : 0xFFAAAAAA;

        final LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        final GradientDrawable background = new GradientDrawable();
        background.setColor(light ? Color.WHITE : 0xFF212121);
        background.setCornerRadius(dp(16));
        root.setBackground(background);
        root.setPadding(0, dp(8), 0, dp(8));

        final View handle = new View(activity);
        final GradientDrawable pill = new GradientDrawable();
        pill.setColor(light ? 0x33000000 : 0x40FFFFFF);
        pill.setCornerRadius(dp(2));
        handle.setBackground(pill);
        final LinearLayout.LayoutParams handleParams =
                new LinearLayout.LayoutParams(dp(36), dp(4));
        handleParams.gravity = Gravity.CENTER_HORIZONTAL;
        handleParams.bottomMargin = dp(6);
        root.addView(handle, handleParams);

        content = new LinearLayout(activity);
        content.setOrientation(LinearLayout.VERTICAL);
        final int maxHeight = Math.round(
                activity.getResources().getDisplayMetrics().heightPixels * 0.78f) - dp(26);
        scroll = new ScrollView(activity) {
            @Override
            protected void onMeasure(final int widthSpec, final int heightSpec) {
                super.onMeasure(widthSpec,
                        MeasureSpec.makeMeasureSpec(maxHeight, MeasureSpec.AT_MOST));
            }
        };
        scroll.addView(content);
        root.addView(scroll);

        dialog = new Dialog(activity);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(root);
        dialog.setCanceledOnTouchOutside(true);
    }

    void showPage(@Nullable final String title, @Nullable final Runnable back,
                  @NonNull final List<Row> rows) {
        content.removeAllViews();
        if (title != null) {
            final LinearLayout header = row();
            header.addView(icon(R.drawable.ic_arrow_back), iconParams());
            header.addView(text(title, textColor, 16), weighted());
            header.setOnClickListener(v -> {
                if (back != null) {
                    back.run();
                }
            });
            content.addView(header);
        }
        for (final Row item : rows) {
            final LinearLayout line = row();
            if (item.icon != 0) {
                line.addView(icon(item.icon), iconParams());
            } else {
                final ImageView check = icon(R.drawable.ic_done);
                check.setVisibility(item.checked ? View.VISIBLE : View.INVISIBLE);
                line.addView(check, iconParams());
            }
            line.addView(text(item.label, textColor, 15), weighted());
            if (item.value != null) {
                line.addView(text(item.value, subColor, 14));
            }
            if (item.chevron) {
                line.addView(text("  \u203A", subColor, 20));
            }
            line.setOnClickListener(v -> item.action.run());
            content.addView(line);
        }
        scroll.scrollTo(0, 0);
    }

    void show() {
        final Window window = dialog.getWindow();
        if (window == null) {
            return;
        }
        window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        window.setGravity(Gravity.BOTTOM);
        window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        window.setDimAmount(0.45f);
        // Not focusable while showing, so fullscreen system bars stay hidden.
        window.addFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE);
        window.getDecorView().setSystemUiVisibility(
                activity.getWindow().getDecorView().getSystemUiVisibility());
        dialog.show();
        final int screenWidth = activity.getResources().getDisplayMetrics().widthPixels;
        window.setLayout(Math.min(dp(440), screenWidth - dp(16)),
                ViewGroup.LayoutParams.WRAP_CONTENT);
        final WindowManager.LayoutParams params = window.getAttributes();
        params.y = dp(8);
        window.setAttributes(params);
        window.clearFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE);
    }

    void dismiss() {
        if (dialog.isShowing() && !activity.isDestroyed()) {
            dialog.dismiss();
        }
    }

    private LinearLayout row() {
        final LinearLayout row = new LinearLayout(activity);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(dp(50));
        row.setPadding(dp(20), 0, dp(20), 0);
        final TypedValue ripple = new TypedValue();
        activity.getTheme().resolveAttribute(
                android.R.attr.selectableItemBackground, ripple, true);
        row.setBackgroundResource(ripple.resourceId);
        row.setClickable(true);
        row.setFocusable(true);
        return row;
    }

    private ImageView icon(@DrawableRes final int res) {
        final ImageView view = new ImageView(activity);
        view.setImageDrawable(ContextCompat.getDrawable(activity, res));
        view.setColorFilter(textColor);
        return view;
    }

    private LinearLayout.LayoutParams iconParams() {
        final LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(dp(24), dp(24));
        params.setMarginEnd(dp(20));
        return params;
    }

    private static LinearLayout.LayoutParams weighted() {
        return new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
    }

    private TextView text(final String value, final int color, final int sp) {
        final TextView view = new TextView(activity);
        view.setText(value);
        view.setTextColor(color);
        view.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        return view;
    }

    private int dp(final int value) {
        return Math.round(value * activity.getResources().getDisplayMetrics().density);
    }
}
