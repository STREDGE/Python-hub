package ru.tihoryadom;

import android.Manifest;
import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.TimePickerDialog;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.provider.Settings;
import android.text.format.DateFormat;
import android.widget.Toast;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Locale;

public final class Reminder extends BroadcastReceiver {
    static final int REQUEST_CODE = 842;
    private static final String CHANNEL = "daily_support";
    private static final String SHOW = "ru.tihoryadom.DAILY_SUPPORT";
    private static final int FLAGS = PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT;

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences("daily_reminder", Context.MODE_PRIVATE);
    }

    private static LocalTime time(Context context) {
        SharedPreferences p = prefs(context);
        return LocalTime.of(p.getInt("hour", 10), p.getInt("minute", 0));
    }

    private static boolean enabled(Context context) {
        return prefs(context).getBoolean("enabled", false);
    }

    private static NotificationManager notifications(Context context) {
        return context.getSystemService(NotificationManager.class);
    }

    private static void channel(Context context) {
        NotificationChannel channel = new NotificationChannel(CHANNEL,
            "Слова поддержки", NotificationManager.IMPORTANCE_DEFAULT);
        channel.setDescription("Одна короткая фраза в день в выбранное время");
        channel.setShowBadge(false);
        notifications(context).createNotificationChannel(channel);
    }

    private static boolean permitted(Context context) {
        NotificationManager manager = notifications(context);
        NotificationChannel channel = manager.getNotificationChannel(CHANNEL);
        return manager.areNotificationsEnabled() && (channel == null ||
            channel.getImportance() != NotificationManager.IMPORTANCE_NONE);
    }

    private static PendingIntent alarm(Context context) {
        return PendingIntent.getBroadcast(context, REQUEST_CODE,
            new Intent(context, Reminder.class).setAction(SHOW), FLAGS);
    }

    private static void schedule(Context context) {
        AlarmManager alarms = context.getSystemService(AlarmManager.class);
        PendingIntent pending = alarm(context);
        alarms.cancel(pending);
        if (!enabled(context)) return;

        ZoneId zone = ZoneId.systemDefault();
        ZonedDateTime now = ZonedDateTime.now(zone);
        LocalDate day = now.toLocalDate();
        LocalTime target = time(context);
        ZonedDateTime next = day.atTime(target).atZone(zone);
        if (!next.isAfter(now) || day.toString().equals(prefs(context).getString("sent", ""))) {
            next = day.plusDays(1).atTime(target).atZone(zone);
        }
        // A wall-clock reminder tolerates Android's batching and power-saving delays.
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.toInstant().toEpochMilli(), pending);
    }

    private static void setEnabled(MainActivity a, boolean on) {
        prefs(a).edit().putBoolean("enabled", on).apply();
        if (!on) notifications(a).cancel(REQUEST_CODE);
        schedule(a);
        open(a);
    }

    static void open(MainActivity a) {
        a.page("Слова поддержки каждый день", a::home);
        channel(a);
        boolean active = enabled(a);
        boolean blocked = !permitted(a);
        a.card(active ? (blocked ? "Уведомления отключены в настройках Android" :
            "Напоминание включено") : "Напоминание выключено");
        a.text("В выбранное время появится одна из готовых фраз. Содержимое дневника и личные слова останутся в приложении.");
        LocalTime t = time(a);
        String label = String.format(Locale.ROOT, "%02d:%02d", t.getHour(), t.getMinute());
        a.soft("Время · " + label, () -> new TimePickerDialog(a, (picker, h, m) -> {
            prefs(a).edit().putInt("hour", h).putInt("minute", m).apply();
            schedule(a);
            open(a);
        }, t.getHour(), t.getMinute(), DateFormat.is24HourFormat(a)).show());
        if (active) {
            a.soft("Выключить напоминание", () -> setEnabled(a, false));
        } else {
            a.button("Включить напоминание", () -> {
                if (Build.VERSION.SDK_INT >= 33 && a.checkSelfPermission(
                    Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                    a.requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQUEST_CODE);
                } else {
                    permission(a);
                }
            });
        }
        if (blocked) {
            a.soft("Настройки уведомлений Android", () -> {
                Intent settings = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, a.getPackageName());
                a.startActivity(settings);
            });
        }
        a.text("Расписание следует местному времени. Android может доставить сообщение позже, особенно в режиме экономии заряда.");
    }

    static void permission(MainActivity a) {
        boolean allowed = permitted(a);
        if (!allowed) {
            Toast.makeText(a, "Для напоминания разрешите уведомления в настройках Android.",
                Toast.LENGTH_LONG).show();
        }
        setEnabled(a, allowed);
    }

    @Override public void onReceive(Context context, Intent intent) {
        if (!enabled(context)) return;
        String action = intent.getAction();
        if (Intent.ACTION_BOOT_COMPLETED.equals(action) || Intent.ACTION_TIME_CHANGED.equals(action)
                || Intent.ACTION_TIMEZONE_CHANGED.equals(action)) {
            schedule(context);
            return;
        }
        if (!SHOW.equals(action)) return;
        channel(context);
        LocalDate today = LocalDate.now();
        SharedPreferences p = prefs(context);
        if (permitted(context) && !today.toString().equals(p.getString("sent", ""))) {
            String[] phrases = MainActivity.PHRASES;
            if (phrases.length > 0) {
                String phrase = phrases[Math.floorMod((int) today.toEpochDay(), phrases.length)];
                Intent launch = new Intent(context, MainActivity.class)
                    .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                PendingIntent open = PendingIntent.getActivity(context, REQUEST_CODE, launch, FLAGS);
                Notification notification = new Notification.Builder(context, CHANNEL)
                    .setSmallIcon(R.drawable.herb)
                    .setContentTitle(context.getString(R.string.app_name))
                    .setContentText(phrase)
                    .setStyle(new Notification.BigTextStyle().bigText(phrase))
                    .setContentIntent(open)
                    .setAutoCancel(true)
                    .build();
                try {
                    notifications(context).notify(REQUEST_CODE, notification);
                    p.edit().putString("sent", today.toString()).apply();
                } catch (SecurityException ignored) {
                    // Android may revoke permission after the initial check.
                }
            }
        }
        schedule(context);
    }
}
