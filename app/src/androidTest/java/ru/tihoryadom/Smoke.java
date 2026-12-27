package ru.tihoryadom;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

/** Runs only against a fresh installation on the CI emulator. */
public final class Smoke extends Instrumentation {
    private MainActivity a;
    private String stage = "launch";

    @Override public void onCreate(Bundle arguments) {
        super.onCreate(arguments);
        start();
    }

    @Override public void onStart() {
        Bundle report = new Bundle();
        int result = Activity.RESULT_CANCELED;
        try {
            Context target = getTargetContext();
            check(target.getSharedPreferences("private-1", Context.MODE_PRIVATE).getAll().isEmpty(),
                    "A fresh emulator install is required");
            Intent intent = new Intent(target, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            a = (MainActivity) startActivitySync(intent);
            waitForIdleSync();
            screen("home", () -> {
                check((a.getWindow().getAttributes().flags & WindowManager.LayoutParams.FLAG_SECURE) != 0,
                        "Secure flag missing");
                check(find(a.box, "Мне не очень хорошо") != null, "Missing main action");
            });
            capture("home");
            for (String id : new String[]{"dog", "garden", "flowers", "find"}) {
                screen(id, () -> new Scenes(a).open(id));
                if (id.equals("dog") || id.equals("garden")) capture(id);
            }
            screen("menu", a::choose);
            screen("last option", () -> {
                check(a.box.getChildAt(a.box.getChildCount()-1)==find(a.box,"Не хочу делать упражнения"),"Everyday must be last");
                click("Не хочу делать упражнения");
            });
            screen("warmth", () -> click("Вода и тепло"));
            screen("shower", () -> click("Прими тёплый душ комфортной температуры."));
            screen("next idea", () -> click("Другая идея"));
            screen("return to categories", () -> click("Все варианты"));
            screen("single idea", () -> click("Предложи одну идею"));
            screen("menu again", a::choose);
            screen("game menu", () -> a.before(11));
            screen("game", () -> click("Начать без оценки"));
            capture("game");
            for (int i=0; i<10; i++) {
                Triples t=new Triples(a);
                screen("game board "+i,t::open);
                screen("game moves "+i, () -> {
                    int[] move = t.firstMove();
                    check(move!=null && move.length>=2, "Unplayable starting board");
                    t.tap(move[0]); t.tap(move[1]);
                    check(t.groups()>=1, "Move did not clear a line");
                });
            }
            for(int practice:new int[]{12,13}){
                screen("four-step start", () -> a.start(practice));
                for(int i=1;i<4;i++)screen("four-step "+i, () -> click("Дальше"));
                screen("four-step end", () -> click("Как я сейчас?"));
                screen("no change", () -> click("Без изменений"));
                screen("another practice", () -> click("Попробовать другую практику"));
            }
            screen("rating", () -> {
                a.page("Проверка", a::home);
                int[] value = {-1};
                a.scale("Оценка", -1, n -> value[0] = n);
                for (int n : new int[]{0, 10, 5}) {
                    click(Integer.toString(n));
                    check(value[0] == n, "Rating selection failed");
                }
            });
            for (String id : new String[]{"breath", "move", "body", "senses", "joy"}) {
                screen(id, () -> new Practice(a).open(id));
                String option = switch (id) {
                    case "breath" -> "Без задержки · 48 с";
                    case "move" -> "Приседание · 30 с";
                    case "body" -> "Коротко · 1 мин";
                    case "senses" -> "Прохлада";
                    default -> "1 мин · Посмотреть в окно и найти красивый цвет";
                };
                screen(id + " start", () -> click(option));
                screen(id + " pause", () -> click("Приостановить"));
                screen(id + " resume", () -> click("Продолжить"));
                screen(id + " exit", () -> click("Выйти из практики"));
            }
            screen("validation", () -> new Reflect(a).open("validate"));
            screen("grounding", () -> new Reflect(a).open("ground"));
            screen("grounding steps", () -> {
                click("Начать");
                click("Вижу предмет");
                for (int i = 0; i < 5; i++) click("Пропустить шаг");
                check(find(a.box, "Снова здесь") != null, "Grounding did not finish");
            });
            screen("reminder", () -> Reminder.open(a));
            screen("help", a::help);
            screen("vault", this::records);
            Journal journal = new Journal(a);
            screen("calendar", journal::open);
            screen("week", () -> click("Неделя"));
            screen("year", () -> click("Год"));
            screen("month", () -> click("Месяц"));
            screen("day", () -> click(LocalDate.now().getDayOfMonth() + "\n2"));
            screen("statistics", () -> click("Динамика тревоги"));
            screen("words", journal::words);
            screen("joy list", journal::joy);
            screen("therapy", journal::therapy);
            screen("start flow", () -> a.before(0));
            screen("before", () -> { click("7"); click("Начать"); });
            screen("breathe", () -> click("Без задержки · 48 с"));
            screen("after", () -> click("Завершить"));
            screen("worse", () -> { click("8"); click("Хуже"); });
            screen("save", () -> {
                click("Сохранить в дневник");
                JSONObject record=a.entries().getJSONObject(1);
                check(record.getInt("before")==7 && record.getInt("after")==8, "Wrong before/after");
                check(find(a.box,"Связаться с кем-то")!=null,"Missing support path");
                click("Попробовать другую практику");
            });
            screen("return home", a::home);
            ui(a::finish);
            report.putString("result", "TIHO_OK");
            result = Activity.RESULT_OK;
        } catch (Throwable problem) {
            report.putString("error", stage + ": " + problem);
            report.putString("stack", Log.getStackTraceString(problem));
        }
        finish(result, report);
    }

    private void records() throws Exception {
        String marker = "Пример № 1 • CI";
        a.record(new JSONObject().put("type", "diary").put("before", 7)
                .put("after", 2).put("note", marker));
        JSONArray entries = a.entries();
        check(entries.length() == 1 && marker.equals(entries.getJSONObject(0).getString("note")),
                "Journal round trip failed");
        String raw = a.getSharedPreferences("private-1", Context.MODE_PRIVATE).getString("entries", "");
        check(!raw.isEmpty() && !raw.contains(marker) && !raw.equals(entries.toString()), "Storage format");
        check(new Vault(a).read("entries").equals(entries.toString()), "Journal reopen failed");
    }

    private void capture(String name) throws Throwable {
        Bitmap[] frame = new Bitmap[1];
        ui(() -> {
            View decor = a.getWindow().getDecorView();
            frame[0] = Bitmap.createBitmap(decor.getWidth(), decor.getHeight(), Bitmap.Config.ARGB_8888);
            decor.draw(new Canvas(frame[0]));
        });
        try (ByteArrayOutputStream stream = new ByteArrayOutputStream()) {
            check(frame[0].compress(Bitmap.CompressFormat.PNG, 100, stream), "Image write failed");
            String encoded = android.util.Base64.encodeToString(stream.toByteArray(),android.util.Base64.NO_WRAP);
            for(int offset=0;offset<encoded.length();offset+=4096){
                Bundle image=new Bundle();
                image.putString("frame_"+name,encoded.substring(offset,Math.min(encoded.length(),offset+4096)));
                sendStatus(2,image);
            }
        } finally {
            frame[0].recycle();
        }
    }

    private void click(String label) {
        View target = find(a.box, label);
        check(target != null && target.isEnabled() && target.performClick(), "Cannot click " + label);
    }

    private static View find(View view, String label) {
        if (view instanceof TextView && label.contentEquals(((TextView) view).getText())) return view;
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                View found = find(group.getChildAt(i), label);
                if (found != null) return found;
            }
        }
        return null;
    }

    private interface Step { void run() throws Exception; }

    private void ui(Step task) throws Throwable {
        AtomicReference<Throwable> error = new AtomicReference<>();
        runOnMainSync(() -> {
            try { task.run(); } catch (Throwable t) { error.set(t); }
        });
        if (error.get() != null) throw error.get();
    }

    private void screen(String name, Step transition) throws Throwable {
        stage = name;
        CountDownLatch rendered = new CountDownLatch(1);
        ui(() -> {
            transition.run();
            View decor = a.getWindow().getDecorView();
            a.box.postOnAnimation(() -> {
                if(a.box.isLaidOut() && a.box.getWidth()>0) rendered.countDown();
                else a.box.addOnLayoutChangeListener(new View.OnLayoutChangeListener(){
                    @Override public void onLayoutChange(View view, int l,int t,int r,int b,int x,int y,int z,int w){
                        if(r>l&&b>t){ view.removeOnLayoutChangeListener(this); rendered.countDown(); }
                    }
                });
            });
            decor.requestLayout();
        });
        check(rendered.await(10, TimeUnit.SECONDS), "No layout frame");
        waitForIdleSync();
        ui(() -> check(a.box.getChildCount() > 0 && a.box.getWidth() > 0 && a.box.getHeight() > 0,
                "Empty page "+a.box.getChildCount()+" / "+a.box.getWidth()+" x "+a.box.getHeight()));
    }

    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }
}
