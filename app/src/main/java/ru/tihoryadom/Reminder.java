package ru.tihoryadom;

import android.Manifest;
import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.TimePickerDialog;
import android.content.ActivityNotFoundException;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.provider.Settings;
import android.text.format.DateFormat;
import android.widget.Button;
import android.widget.LinearLayout;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZonedDateTime;
import java.util.Locale;

public final class Reminder extends BroadcastReceiver {
    // Slot 0 preserves the original preferences, alarm identity and support channel.
    static final int REQUEST_CODE = 842;
    private static final int ALL_DIARY = 4;
    private static final int[] DEFAULT_HOURS = {10,9,14,20};
    private static final String CHANNEL = "daily_support";
    private static final String DIARY = "daily_check_in";
    private static final String SHOW = "ru.tihoryadom.DAILY_SUPPORT";
    private static final String CHECK = "ru.tihoryadom.CHECK_IN.";
    private static final String OPEN = "ru.tihoryadom.OPEN_DIARY";
    private static final int FLAGS = PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT;

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences("daily_reminder", Context.MODE_PRIVATE);
    }

    private static String key(int slot, String field) {
        return slot==0 ? field : "diary."+slot+"."+field;
    }

    static LocalTime time(Context context,int slot) {
        SharedPreferences p=prefs(context);
        return LocalTime.of(p.getInt(key(slot,"hour"),DEFAULT_HOURS[slot]),p.getInt(key(slot,"minute"),0));
    }

    static boolean enabled(Context context,int slot) {
        return prefs(context).getBoolean(key(slot,"enabled"),false);
    }

    private static NotificationManager notifications(Context context) {
        return context.getSystemService(NotificationManager.class);
    }

    private static void channels(Context context) {
        NotificationChannel support = new NotificationChannel(CHANNEL,
                "Слова поддержки", NotificationManager.IMPORTANCE_DEFAULT);
        support.setDescription("Одна короткая фраза в день в выбранное время");
        support.setShowBadge(false);
        NotificationChannel diary = new NotificationChannel(DIARY,
                "Минутка для себя", NotificationManager.IMPORTANCE_DEFAULT);
        diary.setDescription("До трёх напоминаний в день в выбранное время");
        diary.setShowBadge(false);
        notifications(context).createNotificationChannel(support);
        notifications(context).createNotificationChannel(diary);
    }

    private static boolean needsPermission(Context c) {
        return Build.VERSION.SDK_INT>=33 && c.checkSelfPermission(
                Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED;
    }

    private static boolean permitted(Context c,int slot) {
        NotificationManager manager=notifications(c);
        NotificationChannel channel=manager.getNotificationChannel(slot==0 ? CHANNEL : DIARY);
        return !needsPermission(c) && manager.areNotificationsEnabled() && (channel==null ||
                channel.getImportance()!=NotificationManager.IMPORTANCE_NONE);
    }

    private static String action(int slot) {
        return slot==0 ? SHOW : CHECK+slot;
    }

    private static PendingIntent alarm(Context c,int slot) {
        return PendingIntent.getBroadcast(c,REQUEST_CODE+slot,
                new Intent(c,Reminder.class).setAction(action(slot)),FLAGS);
    }

    static ZonedDateTime next(ZonedDateTime now, LocalTime target, String sent) {
        LocalDate day=now.toLocalDate();
        ZonedDateTime candidate=day.atTime(target).atZone(now.getZone());
        if (!candidate.isAfter(now) || day.toString().equals(sent)) {
            candidate=day.plusDays(1).atTime(target).atZone(now.getZone());
        }
        return candidate;
    }

    private static void schedule(Context c,int slot) {
        AlarmManager alarms=c.getSystemService(AlarmManager.class);
        PendingIntent pending=alarm(c,slot);
        alarms.cancel(pending);
        if (!enabled(c,slot)) return;
        ZonedDateTime next=next(ZonedDateTime.now(),time(c,slot),prefs(c).getString(key(slot,"sent"),""));
        // Intentionally inexact. Recompute the local date each day, including DST changes.
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,next.toInstant().toEpochMilli(),pending);
    }

    static void setEnabled(MainActivity a,int slot,boolean on) {
        int first=slot==ALL_DIARY ? 1 : slot, last=slot==ALL_DIARY ? 3 : slot;
        SharedPreferences.Editor edit=prefs(a).edit();
        for (int i=first;i<=last;i++) edit.putBoolean(key(i,"enabled"),on);
        edit.apply();
        for (int i=first;i<=last;i++) {
            if (!on) notifications(a).cancel(REQUEST_CODE+i);
            schedule(a,i);
        }
        open(a);
    }

    static boolean handles(int code) {
        return code>=REQUEST_CODE && code<=REQUEST_CODE+ALL_DIARY;
    }

    private static void enable(MainActivity a,int slot) {
        int code=REQUEST_CODE+slot;
        if (needsPermission(a)) {
            a.requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},code);
        } else permission(a,code);
    }

    static void permission(MainActivity a,int code) {
        if (!handles(code)) return;
        int slot=code-REQUEST_CODE;
        if (permitted(a,slot)) setEnabled(a,slot,true);
        else {
            a.toast("Для напоминаний разреши уведомления в настройках Android.");
            open(a);
        }
    }

    private static String label(Context c,int slot) {
        LocalTime t=time(c,slot);
        return String.format(Locale.ROOT,"%02d:%02d",t.getHour(),t.getMinute());
    }

    private static void editTime(MainActivity a,int slot) {
        LocalTime t=time(a,slot);
        new TimePickerDialog(a,(picker,h,m)->{
            LocalTime chosen=LocalTime.of(h,m);
            if (slot>0) {
                for (int i=1;i<=3;i++) {
                    if (i!=slot && chosen.equals(time(a,i))) {
                        a.toast("Это время уже выбрано для дневника. Попробуй другое.");
                        return;
                    }
                }
            }
            prefs(a).edit().putInt(key(slot,"hour"),h).putInt(key(slot,"minute"),m).apply();
            schedule(a,slot);
            open(a);
        },t.getHour(),t.getMinute(),DateFormat.is24HourFormat(a)).show();
    }

    private static Button control(MainActivity a,String text,boolean active,Runnable click) {
        Button b=new Button(a);
        b.setMinWidth(0);
        b.setMinimumWidth(0);
        b.setAllCaps(false);
        b.setMinHeight(a.dp(50));
        b.setTextSize(16);
        b.setText(text);
        b.setTextColor(active ? 0xffffffff : QuietActivity.INK);
        b.setBackground(a.shape(active ? QuietActivity.MOSS : 0xfafff9ef,16,0xffffffff));
        b.setPadding(a.dp(4),a.dp(5),a.dp(4),a.dp(5));
        b.setOnClickListener(v->click.run());
        return b;
    }

    private static void diaryRow(MainActivity a,int slot) {
        boolean on=enabled(a,slot);
        String time=label(a,slot);
        LinearLayout row=new LinearLayout(a);
        Button clock=control(a,time,false,()->editTime(a,slot));
        clock.setContentDescription("Изменить время напоминания "+slot+". Сейчас "+time);
        clock.setTag("diary-time-"+slot);
        Button switcher=control(a,on ? "Выключить" : "Включить",on,()->{
            if (on) setEnabled(a,slot,false);
            else enable(a,slot);
        });
        switcher.setTag("diary-toggle-"+slot);
        switcher.setContentDescription(switcher.getText()+" напоминание на "+time);
        row.addView(clock,new LinearLayout.LayoutParams(0,-2,1));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1.35f);
        lp.leftMargin=a.dp(8);
        row.addView(switcher,lp);
        a.add(row,-2);
    }

    static void open(MainActivity a) {
        a.page("Напоминания",a::home);
        a.box.setTag("reminder-settings");
        channels(a);
        a.heading("Дневник состояния");
        a.text("Можно выбрать до трёх напоминаний в день. Нажми на время, чтобы изменить его. Из уведомления можно сразу поставить оценку.");
        int active=0;
        for (int i=1;i<=3;i++) {
            if (enabled(a,i)) active++;
            diaryRow(a,i);
        }
        if (active<3) a.soft("Включить все три",()->enable(a,ALL_DIARY));
        if (active>0) a.soft("Выключить все три",()->setEnabled(a,ALL_DIARY,false));
        if (active>0 && !permitted(a,1)) a.card("Уведомления для дневника отключены в Android.");

        a.heading("Слова поддержки");
        boolean support=enabled(a,0);
        a.card(support ? permitted(a,0) ? "Напоминание включено" : "Слова поддержки отключены в Android."
                : "Напоминание выключено");
        a.text("Раз в день появится одна из готовых фраз. Содержимое дневника и личные слова останутся в приложении.");
        a.soft("Время · "+label(a,0),()->editTime(a,0));
        if (support) a.soft("Выключить напоминание",()->setEnabled(a,0,false));
        else a.button("Включить напоминание",()->enable(a,0));
        if (!permitted(a,0) || !permitted(a,1)) {
            a.soft("Настройки уведомлений Android",()->{
                Intent settings=new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(Settings.EXTRA_APP_PACKAGE,a.getPackageName());
                try { a.startActivity(settings); }
                catch (ActivityNotFoundException | SecurityException e) {
                    a.toast("Открой настройки уведомлений приложения в Android.");
                }
            });
        }
        a.text("Расписание следует местному времени. Android может доставить сообщение позже, особенно в режиме экономии заряда.");
    }

    private static Intent launch(Context c) {
        return new Intent(c,MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
    }

    static Intent diaryIntent(Context c) {
        return launch(c).setAction(OPEN);
    }

    static boolean openIfRequested(MainActivity a) {
        Intent launch=a.getIntent();
        if (launch==null || !OPEN.equals(launch.getAction())) {
            if (a.box!=null && "reminder-settings".equals(a.box.getTag())) open(a);
            return false;
        }
        a.setIntent(new Intent(launch).setAction(null));
        new Journal(a).checkIn();
        return true;
    }

    private static void show(Context c,int slot,LocalDate day) {
        boolean diary=slot!=0;
        String[] phrases=MainActivity.PHRASES;
        if (!diary && phrases.length==0) return;
        String title=c.getString(R.string.app_name);
        String channel=diary ? DIARY : CHANNEL;
        String text=diary ? "Если хочется, отметь в дневнике, как ты сейчас."
                : phrases[Math.floorMod((int)day.toEpochDay(),phrases.length)];
        PendingIntent open=PendingIntent.getActivity(c,REQUEST_CODE+slot,
                diary ? diaryIntent(c) : launch(c),FLAGS);
        Notification quiet=new Notification.Builder(c,channel).setSmallIcon(R.drawable.herb)
                .setContentTitle(title).setContentText("Минутка для себя").build();
        Notification notification=new Notification.Builder(c,channel)
                .setSmallIcon(R.drawable.herb)
                .setContentTitle(title).setContentText(text)
                .setStyle(new Notification.BigTextStyle().bigText(text))
                .setVisibility(Notification.VISIBILITY_PRIVATE)
                .setPublicVersion(quiet)
                .setContentIntent(open).setAutoCancel(true).build();
        try {
            notifications(c).notify(REQUEST_CODE+slot,notification);
            prefs(c).edit().putString(key(slot,"sent"),day.toString()).apply();
        } catch (SecurityException ignored) {
            // Access may have been withdrawn after the previous check.
        }
    }

    @Override public void onReceive(Context c,Intent intent) {
        String received=intent.getAction();
        if (Intent.ACTION_BOOT_COMPLETED.equals(received) || Intent.ACTION_TIME_CHANGED.equals(received)
                || Intent.ACTION_TIMEZONE_CHANGED.equals(received)) {
            for (int i=0;i<=3;i++) if (enabled(c,i)) schedule(c,i);
            return;
        }
        for (int i=0;i<=3;i++) {
            if (!action(i).equals(received) || !enabled(c,i)) continue;
            channels(c);
            ZonedDateTime now=ZonedDateTime.now();
            LocalDate day=now.toLocalDate();
            String sent=prefs(c).getString(key(i,"sent"),"");
            if (permitted(c,i) && !day.toString().equals(sent) && !now.toLocalTime().isBefore(time(c,i))) {
                show(c,i,day);
            }
            schedule(c,i);
            return;
        }
    }
}
