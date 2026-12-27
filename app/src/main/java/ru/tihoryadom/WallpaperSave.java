package ru.tihoryadom;

import android.app.Activity;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.widget.Button;

import java.io.IOException;
import java.io.OutputStream;
import java.util.UUID;

/** Export only the picture selected by the user. No storage permission or wallpaper change. */
final class WallpaperSave {
    private static final int CREATE_PNG = 0x5170;
    private static final String PNG = "image/png";
    private final Bitmap image;
    private final Button button;
    private final CharSequence originalLabel;
    private final String name = "Tiho-" + UUID.randomUUID() + ".png";
    private boolean choosing;

    private WallpaperSave(Bitmap image, Button button) {
        this.image = image;
        this.button = button;
        originalLabel = button.getText();
    }

    static void save(MainActivity a, Bitmap image, Button button) {
        if (a.pendingWallpaper != null) {
            a.toast("Предыдущее изображение ещё сохраняется.");
            return;
        }
        if (image == null || image.isRecycled()) {
            a.toast("Сначала открой изображение заново.");
            return;
        }
        WallpaperSave job = new WallpaperSave(image, button);
        a.pendingWallpaper = job;
        button.setEnabled(false);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            job.write(a, null);
            return;
        }
        job.choosing = true;
        button.setText("Выбери папку…");
        Intent create = new Intent(Intent.ACTION_CREATE_DOCUMENT)
                .addCategory(Intent.CATEGORY_OPENABLE)
                .setType(PNG)
                .putExtra(Intent.EXTRA_LOCAL_ONLY, true)
                .putExtra(Intent.EXTRA_TITLE, job.name);
        try {
            a.startActivityForResult(create, CREATE_PNG);
        } catch (RuntimeException unavailable) {
            job.complete(a, null, "Не удалось открыть выбор папки.");
        }
    }

    static boolean result(MainActivity a, int requestCode, int resultCode, Intent data) {
        if (requestCode != CREATE_PNG) return false;
        WallpaperSave job = a.pendingWallpaper;
        if (job == null) {
            // The OS may have reclaimed the process while the document picker was open.
            if (resultCode == Activity.RESULT_OK) a.toast("Открой изображение снова и повтори сохранение.");
            return true;
        }
        if (!job.choosing) return true;
        job.choosing = false;
        Uri uri = data == null ? null : data.getData();
        if (resultCode != Activity.RESULT_OK) {
            job.complete(a, null, null);
        } else if (uri == null || !ContentResolver.SCHEME_CONTENT.equals(uri.getScheme())) {
            job.complete(a, null, "Не удалось открыть выбранный файл.");
        } else {
            job.write(a, uri);
        }
        return true;
    }

    private void write(MainActivity a, Uri document) {
        button.setText("Сохранение…");
        ContentResolver resolver = a.getApplicationContext().getContentResolver();
        new Thread(() -> {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    publish(resolver);
                } else {
                    if (document == null) throw new IOException("Missing document");
                    encode(resolver, document);
                }
                a.runOnUiThread(() -> complete(a, document == null ? "Сохранено в галерею" : "Файл сохранён",
                        document == null ? "Обои в альбоме «Тихо рядом»." : "Обои в выбранной папке."));
            } catch (IOException | RuntimeException error) {
                a.runOnUiThread(() -> complete(a, null,
                        "Не удалось сохранить обои. Проверь свободное место и попробуй снова."));
            }
        }, "wallpaper-png").start();
    }

    @android.annotation.TargetApi(Build.VERSION_CODES.Q)
    private void publish(ContentResolver resolver) throws IOException {
        ContentValues values = new ContentValues();
        values.put(MediaStore.Images.Media.DISPLAY_NAME, name);
        values.put(MediaStore.Images.Media.MIME_TYPE, PNG);
        values.put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/Тихо рядом/");
        values.put(MediaStore.Images.Media.IS_PENDING, 1);
        Uri uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
        if (uri == null) throw new IOException("Gallery insert failed");
        boolean published = false;
        try {
            encode(resolver, uri);
            values.clear();
            values.put(MediaStore.Images.Media.IS_PENDING, 0);
            if (resolver.update(uri, values, null, null) != 1) {
                throw new IOException("Gallery update failed");
            }
            published = true;
        } finally {
            if (!published) resolver.delete(uri, null, null);
        }
    }

    private void encode(ContentResolver resolver, Uri uri) throws IOException {
        try (OutputStream out = resolver.openOutputStream(uri, "w")) {
            if (out == null || !image.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                throw new IOException("PNG write failed");
            }
            out.flush();
        }
    }

    private void complete(MainActivity a, String label, String message) {
        if (a.pendingWallpaper != this) return;
        a.pendingWallpaper = null;
        if (a.isFinishing() || a.isDestroyed()) return;
        button.setEnabled(label == null);
        button.setText(label == null ? originalLabel : label);
        if (message != null) a.toast(message);
    }
}
