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
                check(find(a.box, "Мне сейчас нехорошо") != null, "Missing main action");
            });
            capture("home");
            screen("dog", () -> a.start(7));
            capture("dog");
            screen("garden", () -> a.start(8));
            screen("garden care", () -> {
                ViewGroup plants = (ViewGroup)a.box.getChildAt(2);
                for(int j=0;j<3;j++){
                    plants.getChildAt(j).performClick();
                    click("Полить");
                    click("Удобрить");
                    click("Протереть листья");
                }
                check(a.read("garden.v1").equals("511"),"Some care steps were missed");
            });
            screen("garden restored", () -> new Scenes(a).open("garden"));
            capture("garden");
            museum();
            digitSearch();
            screen("menu", a::choose);
            screen("last option", () -> {
                check(a.box.getChildAt(a.box.getChildCount()-1)==find(a.box,"Не хочу делать упражнения"),"Everyday must be last");
                click("Не хочу делать упражнения");
            });
            screen("warmth", () -> click("Вода и тепло"));
            int[] priorCount = new int[1];
            ui(()->priorCount[0]=a.entries().length());
            screen("shower", () -> click("Прими тёплый душ комфортной температуры."));
            screen("next idea", () -> click("Другая идея"));
            screen("save next idea", () -> {
                check(a.entries().length()==priorCount[0]+1,"Suggestion created history");
                click("Выбрать");
                check(a.entries().length()==priorCount[0]+2,"Explicit choice missing");
            });
            screen("return to categories", () -> click("Все варианты"));
            screen("single idea", () -> click("Предложи одну идею"));
            screen("menu again", a::choose);
            screen("record blanket",()->{
                check(a.entries().length()==priorCount[0]+2,"Random idea recorded automatically");
                click("Не хочу делать упражнения");click("Вода и тепло");click("Укутайся в любимый плед.");
                JSONObject blanket=a.entries().getJSONObject(priorCount[0]+2);
                check(blanket.getBoolean("everyday") && "Вода и тепло".equals(blanket.getString("category"))
                    && blanket.getString("name").contains("плед") && blanket.getInt("after")==-1,"Everyday history");
            });
            screen("calendar of unscored practice",()->new Journal(a).open());
            screen("day with blanket",()->{
                TextView day=a.box.findViewWithTag("day-"+LocalDate.now());
                check(day.getText().toString().endsWith("●✓"),"Unscored day must not have a number");
                day.performClick();
            });
            screen("deferred rating",()->click("Отметить результат"));
            screen("helped",()->click("Легче"));
            screen("verify blanket",()->{
                check(a.entries().getJSONObject(priorCount[0]+2).getString("change").equals("Легче"),"Deferred outcome missing");
                new Journal(a).allOutcomes();
            });
            capture("outcomes");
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
                    for(int j=1;j<6 && t.groups()<6;j++){
                        move=t.firstMove();check(move!=null,"Board stuck");t.tap(move[0]);t.tap(move[1]);
                    }
                    check(t.groups()==6 && t.firstMove()==null, "Six lines required");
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
            screen("calendar", () -> {
                // Populate only this clean test installation with synthetic history.
                JSONArray demo=a.entries();
                LocalDate now=LocalDate.now();
                int[] example={3,4,0,6,8,2,7,5,4,3,1,6,2};
                for(int d=1;d<now.getDayOfMonth();d++){
                    if(d%4==0 || d%7==3)continue;
                    long millis=now.withDayOfMonth(d).atTime(12,30).atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli();
                    demo.put(new JSONObject().put("type","diary").put("time",millis).put("after",example[d%example.length]));
                }
                a.replaceEntries(demo);
                journal.open();
            });
            capture("calendar");
            screen("week", () -> click("Неделя"));
            screen("year", () -> click("Год"));
            screen("month", () -> click("Месяц"));
            screen("day", () -> {
                TextView day=a.box.findViewWithTag("day-"+LocalDate.now());
                check(day.getText().toString().endsWith("2✓"),"Daily mark");
                day.performClick();
                check(find(a.box,"До 7   →   после 2")!=null,"Day detail");
            });
            screen("statistics", () -> click("Динамика тревоги и состояния"));
            screen("words", journal::words);
            screen("collection",()->click("Выбрать тёплые слова"));
            screen("keep words",()->{
                int before=a.entries().length();
                click("♡  Как хорошо, что ты есть.");
                check(a.entries().length()==before+1,"Did not save a warm phrase");
            });
            screen("joy list", journal::joy);
            screen("therapy", journal::therapy);
            screen("start flow", () -> a.before(0));
            screen("before", () -> { click("7"); click("Начать"); });
            int[] length={0};
            ui(()->length[0]=a.entries().length());
            screen("breathe", () -> click("Начать 4–2–4 · 1 мин"));
            awaitText("Вдох",2000);
            awaitText("Задержка",6000);
            awaitText("Пропустить задержку",1000);
            capture("pause");
            awaitText("Выдох",4500);
            screen("after", () -> click("Завершить"));
            screen("worse", () -> { click("8"); click("Хуже"); });
            screen("save", () -> {
                check(a.entries().length()==length[0],"No automatic history");
                JSONObject record=a.entries().getJSONObject(length[0]-1);
                check("Хуже".equals(record.getString("change")), "No automatic feedback");
                click("Сохранить заметку");
                check(a.entries().length()==length[0],"Duplicate on note save");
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

    private void artTap(ArtView view, float x, float y) {
        long t=android.os.SystemClock.uptimeMillis();
        for (int action : new int[]{0,1}) {
            android.view.MotionEvent e=android.view.MotionEvent.obtain(t,t+action*24,action,view.screenX(x),view.screenY(y),0);
            try { check(view.dispatchTouchEvent(e), "Painting did not receive tap"); }
            finally { e.recycle(); }
        }
    }

    private void museum() throws Throwable {
        Gallery colors = new Gallery(a,true);
        screen("open colors",colors::open);
        capture("colors");
        screen("color hit testing",()->{
            check(colors.view.getWidth()>0, "No painting");
            artTap(colors.view,319f/570,180f/445);
            check(colors.shades.count[0]==1,"Red quilt");
            artTap(colors.view,319f/570,180f/445);
            check(colors.shades.remaining()==14,"Duplicate counted");
            for (int i=0; i<5; i++) {
                int left=Shades.GOAL[i]-colors.shades.count[i];
                for(int j=0;j<left;j++){
                    int before=colors.shades.remaining();
                    colors.hint();
                    check(colors.view.performClick() && colors.shades.remaining()==before-1,"Unreachable hue "+i+" at "+j);
                }
                check(colors.shades.count[i]==Shades.GOAL[i],"Missing hue "+i);
            }
            check(colors.shades.remaining()==0, "Color set incomplete");
        });
        String[] scenes={"portrait","ambassadors","winter"};
        for (int i=0;i<4;i++) {
            int which=i%3;
            Gallery search=new Gallery(a,false);
            screen("next painting "+which,search::open);
            check(search.painting==which,"Painting rotation");
            if(i<3) capture(scenes[i]);
            screen("details "+which,()->{
                artTap(search.view,.55f,.52f);
                check(search.step==0,"Miss counted");
                for(Details d:Details.SETS[which]){
                    int before=search.step;
                    search.hint();
                    search.hint();
                    artTap(search.view,d.x,d.y);
                    check(search.step==before+1, "Zoomed target "+d.name);
                }
            });
        }
    }

    private void digitSearch() throws Throwable {
        Digits first = new Digits(a);
        screen("digits",first::open);
        capture("digits");
        int digit=first.target(), pos=first.position();
        Digits next=new Digits(a);
        screen("reopen digits",next::open);
        screen("new target",()->{
            check(next.target()!=digit && next.position()!=pos,"Same digit on re-entry");
            int last=next.target(), previous=next.position();
            next.tap((previous+1)%81);
            check(!next.found(),"Distractor counted");
            click("Показать область");
            click("Показать цифру");
            next.tap(previous);
            check(next.found(),"Target missed");
            click("Ещё одна сетка");
            check(!next.found() && next.target()!=last && next.position()!=previous,"No new grid");
        });
        screen("persist digit",()->{
            String saved = new Vault(a).read("digitsLast");
            check(saved.equals(next.target()+":"+next.position()),"Last grid not saved");
        });
    }

    private void awaitText(String label, long timeout) throws Throwable {
        stage="wait for "+label;
        long until=android.os.SystemClock.uptimeMillis()+timeout;
        boolean[] seen={false};
        while(android.os.SystemClock.uptimeMillis()<until){
            ui(()->seen[0]=find(a.box,label)!=null);
            if(seen[0])return;
            android.os.SystemClock.sleep(90);
        }
        throw new AssertionError("Missing "+label);
    }

    private void records() throws Exception {
        int base=a.entries().length();
        String marker = "Пример № 1 • CI";
        a.record(new JSONObject().put("type", "diary").put("before", 7)
                .put("after", 2).put("note", marker));
        JSONArray entries = a.entries();
        check(entries.length() == base+1 && marker.equals(entries.getJSONObject(base).getString("note")),
                "Journal round trip failed");
        check(!a.getSharedPreferences("private-1", Context.MODE_PRIVATE).contains("entries"),"Legacy journal");
        check(a.getDatabasePath("journal.db").isFile(),"Missing private database");
        try (android.database.sqlite.SQLiteDatabase db=android.database.sqlite.SQLiteDatabase.openDatabase(
                 a.getDatabasePath("journal.db").getPath(),null,android.database.sqlite.SQLiteDatabase.OPEN_READONLY);
             android.database.Cursor rows=db.rawQuery("SELECT payload FROM journal WHERE part=0",null)){
            check(rows.moveToFirst() && !new String(rows.getBlob(0),java.nio.charset.StandardCharsets.UTF_8)
                .contains(marker),"Plaintext diary");
        }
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
