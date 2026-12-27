package ru.tihoryadom;

import android.app.Dialog;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.RippleDrawable;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Reparent the interactive painting, keeping its current targets, marks and gestures. */
final class ArtLightbox {
    private static final int CREAM = 0xfffbf8ee;

    private ArtLightbox() {}

    static Dialog show(MainActivity a, ArtView view, TextView prompt, String caption, Runnable hint) {
        ViewGroup original = (ViewGroup) view.getParent();
        int index = original.indexOfChild(view);
        ViewGroup.LayoutParams layout = view.getLayoutParams();

        Dialog dialog = new Dialog(a, android.R.style.Theme_Material_Light_NoActionBar_Fullscreen);
        Window window = dialog.getWindow();
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        window.setBackgroundDrawable(new ColorDrawable(CREAM));
        window.setNavigationBarColor(CREAM);
        window.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        dialog.setCanceledOnTouchOutside(false);

        TextView title = new TextView(a);
        title.setText(caption);
        title.setGravity(Gravity.CENTER);
        title.setTypeface(Typeface.SERIF, Typeface.ITALIC);
        title.setTextColor(0xff49513c);
        title.setTextSize(14);
        title.setPadding(a.dp(6), a.dp(6), a.dp(6), a.dp(4));

        ScrollView toolbar = new ScrollView(a);
        LinearLayout tools = new LinearLayout(a);
        tools.setOrientation(LinearLayout.VERTICAL);
        toolbar.addView(tools, -1, -2);
        TextView instruction = new TextView(a);
        instruction.setTextColor(QuietActivity.INK);
        instruction.setTextSize(16);
        instruction.setGravity(Gravity.CENTER);
        instruction.setPadding(a.dp(5), a.dp(6), a.dp(5), a.dp(8));
        instruction.setText(prompt.getText());
        instruction.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        tools.addView(instruction, -1, -2);

        LinearLayout zoom = new LinearLayout(a);
        tools.addView(zoom, -1, -2);
        action(a, zoom, "−", "Уменьшить", 1, false, () -> view.zoom(.5f));
        action(a, zoom, "+", "Увеличить", 1, false, () -> view.zoom(2f));
        action(a, zoom, "Целиком", "Показать всю картину", 2, false, () -> view.zoom(1f));
        LinearLayout buttons = new LinearLayout(a);
        tools.addView(buttons, -1, -2);
        action(a, buttons, "Подсказка", "Подсказка", 1, false, hint);
        action(a, buttons, "Закрыть", "Закрыть", 1, true, dialog::dismiss);

        TextWatcher mirror = new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                instruction.setText(s.toString());
            }
            @Override public void afterTextChanged(Editable s) {}
        };
        original.removeView(view);
        Runnable restore = () -> {
            prompt.removeTextChangedListener(mirror);
            if (view.getParent() == original) return;
            if (view.getParent() instanceof ViewGroup parent) parent.removeView(view);
            original.addView(view, Math.min(index, original.getChildCount()), layout);
        };
        try {
            prompt.addTextChangedListener(mirror);
            dialog.setOnDismissListener(ignored -> restore.run());
            dialog.setContentView(new Viewer(a, view, title, toolbar));
            if (view.zoomLevel() == 1f) view.zoom(2f);
            window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
            dialog.show();
            return dialog;
        } catch (RuntimeException error) {
            restore.run();
            throw error;
        }
    }

    private static void action(MainActivity a, LinearLayout row, String text, String description,
                               float weight, boolean primary, Runnable click) {
        Button b = new Button(a);
        b.setAllCaps(false);
        b.setMinWidth(0);
        b.setMinimumWidth(0);
        b.setMinHeight(a.dp(48));
        b.setText(text);
        b.setTextSize(text.length() == 1 ? 24 : 15);
        b.setTextColor(primary ? Color.WHITE : QuietActivity.INK);
        b.setContentDescription(description);
        b.setStateListAnimator(null);
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x33748152),
            a.shape(primary ? QuietActivity.MOSS : QuietActivity.PALE, 16, 0), null));
        b.setPadding(a.dp(2), a.dp(4), a.dp(2), a.dp(4));
        b.setOnClickListener(v -> click.run());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, weight);
        lp.setMargins(a.dp(3), a.dp(3), a.dp(3), a.dp(3));
        row.addView(b, lp);
    }

    /** Give the painting an exact viewport. Keep controls alongside it on wide displays. */
    private static final class Viewer extends ViewGroup {
        private final View art, caption, tools;
        private final int gap, rail;
        private boolean wide;

        Viewer(MainActivity a, View art, View caption, View tools) {
            super(a);
            this.art = art;
            this.caption = caption;
            this.tools = tools;
            gap = a.dp(6);
            rail = a.dp(256);
            addView(art, new LayoutParams(-1, -1));
            addView(caption, new LayoutParams(-1, -2));
            addView(tools, new LayoutParams(-1, -2));
        }

        private int exact(int size) {
            return MeasureSpec.makeMeasureSpec(Math.max(1, size), MeasureSpec.EXACTLY);
        }

        private int limit(int size) {
            return MeasureSpec.makeMeasureSpec(Math.max(1, size), MeasureSpec.AT_MOST);
        }

        @Override protected void onMeasure(int ws, int hs) {
            int w = MeasureSpec.getSize(ws), h = MeasureSpec.getSize(hs);
            setMeasuredDimension(w, h);
            int width = w - 2 * gap, height = h - 2 * gap;
            wide = width > height && width >= rail * 2;
            int panel = wide ? Math.min(rail, width * 2 / 5) : width;
            tools.measure(exact(panel), limit(wide ? height : height * 2 / 5));
            int canvasWidth = width - (wide ? panel + gap : 0);
            int canvasHeight = height - (wide ? 0 : tools.getMeasuredHeight() + gap);
            caption.measure(exact(canvasWidth), limit(canvasHeight / 3));
            art.measure(exact(canvasWidth), exact(canvasHeight - caption.getMeasuredHeight()));
        }

        @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
            int right = gap + art.getMeasuredWidth();
            int bottom = gap + art.getMeasuredHeight();
            art.layout(gap, gap, right, bottom);
            caption.layout(gap, bottom, right, bottom + caption.getMeasuredHeight());
            int x = wide ? right + gap : gap;
            int y = wide ? (getHeight() - tools.getMeasuredHeight()) / 2 : caption.getBottom() + gap;
            tools.layout(x, y, x + tools.getMeasuredWidth(), y + tools.getMeasuredHeight());
        }
    }
}
