package ru.tihoryadom;

import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Typeface;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** A private preview. Only an explicit save passes the displayed bitmap to the gallery. */
final class Wallpaper {
    private static final String[] THEMES = {"Луг", "Веточка"};
    private static final String SAVE = android.os.Build.VERSION.SDK_INT>=29 ? "Сохранить в галерею" : "Сохранить в папку";
    private static final ExecutorService RENDERER = Executors.newSingleThreadExecutor();
    private final MainActivity a;
    private final String phrase;
    private final LinearLayout page;
    private final Button[] choices = new Button[THEMES.length];
    private final FrameLayout frame;
    private final ImageView preview;
    private final TextView message;
    private final Button save;
    private int wanted = -1;
    private boolean rendering;
    private Bitmap displayed;

    static void open(MainActivity a, String phrase, Runnable back) {
        a.page("Обои", back);
        new Wallpaper(a, phrase).select(0);
    }

    private Wallpaper(MainActivity activity, String text) {
        a = activity;
        phrase = text;
        page = a.box;
        LinearLayout row = new LinearLayout(a);
        row.setOrientation(LinearLayout.HORIZONTAL);
        a.add(row, -2);
        for (int i = 0; i < THEMES.length; i++) {
            int index = i;
            Button b = choices[i] = new Button(a);
            b.setText(THEMES[i]);
            b.setAllCaps(false);
            b.setTextSize(17);
            b.setMinHeight(a.dp(48));
            b.setMinWidth(0);
            b.setPadding(a.dp(6), a.dp(6), a.dp(6), a.dp(6));
            b.setStateListAnimator(null);
            b.setOnClickListener(v -> select(index));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
            lp.setMargins(a.dp(3), 0, a.dp(3), 0);
            row.addView(b, lp);
        }

        frame = new FrameLayout(a);
        frame.setBackground(a.shape(0xfffaf7ed, 18, 0));
        frame.setClipToOutline(true);
        frame.setElevation(a.dp(4));
        LinearLayout.LayoutParams photo = new LinearLayout.LayoutParams(a.dp(160), a.dp(347));
        photo.gravity = Gravity.CENTER_HORIZONTAL;
        photo.topMargin = a.dp(16);
        photo.bottomMargin = a.dp(8);
        page.addView(frame, photo);
        preview = new ImageView(a);
        preview.setScaleType(ImageView.ScaleType.FIT_CENTER);
        frame.addView(preview, -1, -1);
        View viewport = (View) page.getParent();
        viewport.addOnLayoutChangeListener((v, l, t, r, b, oldL, oldT, oldR, oldB) -> {
            int available = r - l - page.getPaddingLeft() - page.getPaddingRight();
            int height = Math.round((b - t) * .53f);
            int width = Math.min(available, Math.round(height * 1080f / 2340f));
            if (width > 0 && width != photo.width) {
                photo.width = width;
                photo.height = Math.round(width * 2340f / 1080f);
                frame.setLayoutParams(photo);
            }
        });

        message = a.text("");
        message.setGravity(Gravity.CENTER);
        message.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        a.label("Сохранённое изображение будет видно в галерее. Если включена синхронизация, оно может попасть в облако.",14);
        save = a.button(SAVE, () -> savePreview());
        a.text("Чтобы поставить обои, открой изображение в галерее и выбери в меню «Установить как» → «Обои».");
    }

    private void savePreview() {
        Bitmap image = displayed;
        if (image != null && !rendering && save.isEnabled()) WallpaperSave.save(a, image, save);
    }

    private void select(int index) {
        if (a.pendingWallpaper != null) {
            a.toast("Подожди, пока сохранятся обои.");
            return;
        }
        if (index == wanted && (rendering || displayed != null)) return;
        wanted = index;
        for (int i = 0; i < choices.length; i++) {
            Button b = choices[i];
            boolean active = i == index;
            b.setSelected(active);
            b.setTypeface(Typeface.DEFAULT, active ? Typeface.BOLD : Typeface.NORMAL);
            b.setTextColor(active ? 0xffffffff : QuietActivity.INK);
            b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x33748152),
                a.shape(active ? QuietActivity.MOSS : QuietActivity.PAPER, 20, 0), null));
        }
        // Never recycle a displayed image. Android or the save worker may still be using it.
        displayed = null;
        preview.setImageDrawable(null);
        preview.setTag(null);
        preview.setContentDescription(null);
        save.setEnabled(false);
        save.setAlpha(.5f);
        save.setText(SAVE);
        frame.setVisibility(View.VISIBLE);
        message.setVisibility(View.VISIBLE);
        message.setText("Готовим обои…");
        if (!rendering) render(index);
    }

    private void render(int index) {
        rendering = true;
        RENDERER.execute(() -> {
            try {
                Bitmap image = WallpaperArt.render(a, phrase, index);
                a.runOnUiThread(() -> complete(index, image, false));
            } catch (IllegalArgumentException tooLong) {
                a.runOnUiThread(() -> complete(index, null, true));
            } catch (Exception | OutOfMemoryError unavailable) {
                a.runOnUiThread(() -> complete(index, null, false));
            }
        });
    }

    private void complete(int index, Bitmap image, boolean tooLong) {
        rendering = false;
        boolean here = !a.isFinishing() && !a.isDestroyed() && a.box == page;
        if (!here || wanted != index) {
            if (image != null) image.recycle();
            if (here) render(wanted);
            return;
        }
        if (image == null) {
            frame.setVisibility(View.GONE);
            message.setText(tooLong ? "Фраза не помещается на обоях. Попробуй выбрать более короткую."
                : "Обои не загрузились. Нажми на название фона, чтобы попробовать ещё раз.");
            return;
        }
        displayed = image;
        preview.setImageBitmap(image);
        preview.setContentDescription(THEMES[index] + ". " + phrase + " Подпись «" + a.getString(R.string.app_name) + "»");
        preview.setTag("wallpaper");
        message.setVisibility(View.GONE);
        save.setAlpha(1f);
        save.setEnabled(true);
    }
}
