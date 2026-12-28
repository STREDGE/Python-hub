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
            check("Рядом".contentEquals(a.getApplicationInfo().loadLabel(a.getPackageManager())), "Launcher name");
            waitForIdleSync();
            companionChoice();
            screen("home", () -> {
                check((a.getWindow().getAttributes().flags & WindowManager.LayoutParams.FLAG_SECURE) != 0,
                        "Secure flag missing");
                check(find(a.box, "Мне сейчас плохо") != null, "Missing main action");
            });
            capture("home");
            menu();
            music();
            screen("dog", () -> a.start(7));
            capture("dog");
            for(int visit=1;visit<=5;visit++){
                int look=visit%5;
                screen("puppy visit "+visit,()->{
                    new Scenes(a).open("dog");
                    check(a.read("dog.look.v1").equals(""+look),"Puppy rotation");
                });
            }
            screen("garden", () -> {
                a.start(8);
                check(a.box.findViewWithTag("together-water")==null,"Unrelated tap scene in garden");
            });
            capture("care");
            screen("choose garden tools", () -> {
                ViewGroup plants = (ViewGroup)a.box.getChildAt(2);
                String[] tools={"Лейка","Удобрение","Салфетка"};
                String[] names={"Белая ромашка","Розовая ромашка","Фиолетовая ромашка"};
                click("Лейка");click("Розовая ромашка");
                check(a.read("garden.v1").isEmpty()||a.read("garden.v1").equals("0"),"Wrong tool counted");
                for(int p: new int[]{1,0,2})for(int step=0; step<3; step++){
                    click(tools[(p+step)%3]);
                    if(step==1)plants.getChildAt(p).performClick();
                    else click(names[p]);
                }
                check(a.read("garden.v1").equals("511"),"Some care steps were missed");
            });
            awaitText("Как ты сейчас?",5000);
            screen("garden restored", () -> new Scenes(a).open("garden"));
            capture("garden");
            screen("new plants",()->{
                click("Посадить новые цветы");
                click("Удобрение");click("Белая ромашка");
                check(a.read("garden.v1").equals("2"),"Garden did not change");
            });
            screen("unfinished garden",()->{
                new Scenes(a).open("garden");
                check(a.read("garden.v1").equals("2") && a.read("garden.order.v1").equals("1"),"Lost partial garden");
            });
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
            ui(()->{
                ViewGroup board=a.box.findViewWithTag("friends-board");
                boolean[] seen=new boolean[4];
                for(int i=0;i<board.getChildCount();i++){
                    String label=board.getChildAt(i).getContentDescription().toString();
                    boolean known=false;
                    for(int n=0;n<4;n++)if(label.startsWith(CompanionArt.NAMES[n]+",")){seen[n]=true;known=true;}
                    check(known,"Unknown match piece");
                }
            });
            capture("game");
            for (int i=0; i<10; i++) {
                Triples t=new Triples(a);
                screen("game board "+i,t::open);
                int theme=(i+2)%5;
                screen("game moves "+i, () -> {
                    check(a.read("triples.theme.next").equals(""+theme),"Board theme did not rotate");
                    int[] move = t.firstMove();
                    check(move!=null && move.length>=2, "Unplayable starting board");
                    t.tap(move[0]); t.tap(move[1]);
                    check(t.groups()>=1 && t.groups()<9, "Move did not clear a line");
                    for(int j=1;j<9 && t.groups()<9;j++){
                        move=t.firstMove();check(move!=null,"Board stuck");t.tap(move[0]);t.tap(move[1]);
                    }
                    check(t.groups()==9 && t.firstMove()==null, "Nine lines required");
                });
                if(i==9)awaitText("Как ты сейчас?",5000);
            }
            for(int practice:new int[]{12,13}){
                screen("four-step start", () -> a.start(practice));
                for(int i=1;i<4;i++)screen("four-step "+i, () -> click("Дальше"));
                screen("four-step end", () -> click("Как я сейчас?"));
                screen("no change", () -> click("Без изменений"));
                screen("another practice", () -> click("Попробовать другую практику"));
            }
            screen("needs", ()->{
                a.start(12);
                ((TextView)a.box.findViewWithTag("moment-draft")).setText("Сложный разговор");
                click("Дальше");
                check(((TextView)a.box.findViewWithTag("guided-response")).getText().toString().startsWith("Спасибо"),"Missing care after event");
            });
            capture("needsstart");
            screen("typed need",()->{
                click("Дальше");
                ((TextView)a.box.findViewWithTag("moment-draft")).setText("Мне не хватает ясности");
                click("Дальше");
                check(find(a.box,"Что хочется прояснить?")!=null,"Need phrase");
                a.onBackPressed();
                ((TextView)a.box.findViewWithTag("moment-draft")).setText("Вдохновения");
                click("Дальше");
                check(find(a.box,"Записать один маленький шаг, который мне по силам")!=null,"Custom need");
                a.onBackPressed();
            });
            String[] needs={"Контакта","Отдыха","Личного пространства","Ясности"};
            String[] action={"Предложить вместе выпить чаю","Прилечь на пять минут в тишине",
                "Перейти в тихое место, где можно побыть наедине","Разделить то, что точно известно, и мои предположения"};
            for (int k=0;k<needs.length;k++){
                int j=k;
                screen("need "+j,()->{
                    click(needs[j]);
                    if(j>0)check(find(a.box,action[j-1])==null,"Unrelated advice");
                    check(find(a.box,action[j])!=null,"Missing relevant action");
                });
                if(k==3)capture("clarity");
                screen("select and return "+j,()->{click(action[j]);a.onBackPressed();});
            }
            screen("skip need",()->{
                click("Пропустить шаг");
                check(find(a.box,action[3])==null,"Old advice on skip");
            });
            screen("save chosen need",()->{
                a.onBackPressed();
                click("Ясности");
                click("Сохранить для встречи и завершить");
                JSONArray entries=a.entries();
                String note=entries.getJSONObject(entries.length()-1).getString("note");
                check(note.contains("Что хочется прояснить?") && note.contains(action[3])
                    && !note.contains(action[0]) && !note.contains(action[1])
                    && !note.contains(action[2]),"Saved unrelated guidance");
            });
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
                if(id.equals("body")){android.os.SystemClock.sleep(1050);capture("musclescreen");}
                screen(id + " pause", () -> click("Приостановить"));
                screen(id + " resume", () -> click("Продолжить"));
                screen(id + " exit", () -> click("Выйти из практики"));
            }
            for(String option:new String[]{"Приседание","Прыжки на месте"}){
                screen("movement "+option,()->{a.start(4);click(option+" · 30 с");});
                android.os.SystemClock.sleep(option.startsWith("Прис")?2300:890);
                capture(option.startsWith("Прис")?"squat":"jump");
                screen("movement complete",()->{click("Завершить");check(find(a.box,"Помогло ли тебе движение?")!=null,"No movement check-in");});
                if(option.startsWith("Прис"))capture("movesdone");
                screen("response to movement",()->{
                    click("Без изменений");
                    JSONArray all=a.entries();
                    check(all.getJSONObject(all.length()-1).optString("change").equals("Без изменений"),"No movement outcome");
                });
            }
            screen("validation", () -> new Reflect(a).open("validate"));
            screen("grounding", () -> new Reflect(a).open("ground"));
            ui(()->{checkPaper();checkRail(true);});
            capture("ground");
            screen("calendar on sticker", () -> {
                check(a.box.findViewWithTag("ground-calendar")!=null,"Missing today's date");
                check(a.getWindow().getDecorView().findViewWithTag("inner-logo")!=null,"No inner wordmark");
                click("Начать");
            });
            android.os.SystemClock.sleep(1250);
            ui(()->{
                checkPaper();
                TextView clock=a.box.findViewWithTag("ground-clock");
                check(clock!=null && a.box.findViewWithTag("ground-flower")!=null && clock.getText().toString().startsWith("Практика идёт"), "Missing flower clock");
            });
            capture("objects");
            screen("grounding steps", () -> {
                click("Вижу предмет");
                for (int i = 0; i < 5; i++) click("Пропустить шаг");
                check(a.box.findViewWithTag("praise")!=null && find(a.box,"Легче")!=null, "Grounding did not finish");
            });
            screen("reminder", () -> {
                Reminder.open(a);
                int[] defaults={10,9,14,20};
                for(int slot=0;slot<4;slot++) {
                    check(!Reminder.enabled(a,slot) && Reminder.time(a,slot).equals(java.time.LocalTime.of(defaults[slot],0)), "Default reminders");
                    if(slot>0)check(a.box.findViewWithTag("diary-time-"+slot)!=null && a.box.findViewWithTag("diary-toggle-"+slot)!=null, "Missing time slot");
                }
                var now=java.time.ZonedDateTime.parse("2026-03-28T13:00:00+01:00[Europe/Paris]");
                check(Reminder.next(now,Reminder.time(a,1),"").equals(now.plusDays(1).withHour(9)), "Next morning across DST");
                check(Reminder.next(now,Reminder.time(a,2),"").equals(now.withHour(14)), "Afternoon");
                check(Reminder.next(now,Reminder.time(a,3),"2026-03-28").equals(now.plusDays(1).withHour(20)), "Already sent");
                click("Включить все три");
                for(int i=0;i<4;i++)check(Reminder.enabled(a,i)==(i>0),"Separate diary reminders");
            });
            capture("reminders");
            screen("reminder tap", () -> {
                a.box.findViewWithTag("diary-toggle-2").performClick();
                check(Reminder.enabled(a,1) && !Reminder.enabled(a,2) && Reminder.enabled(a,3),"Independent toggles");
                click("Выключить все три");
                for(int i=0;i<4;i++)check(!Reminder.enabled(a,i),"Disable reminders");
                a.setIntent(Reminder.diaryIntent(a));
                check(Reminder.openIfRequested(a) && find(a.box,"Сохранить оценку")!=null && !Reminder.openIfRequested(a),"Diary routing");
                click("10");
            });
            capture("checkin");
            screen("quick entry", () -> {
                int count=a.entries().length();
                click("Сохранить оценку");
                check(a.entries().length()==count+1 && a.entries().getJSONObject(count).getInt("after")==10,"Quick entry saved once");
                TextView mean=a.box.findViewWithTag("day-mean");
                check(mean.getText().toString().endsWith("· 10"), "Missing ratings ignored");
            });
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
            screen("week", () -> {
                click("Неделя");
                TextView day=a.box.findViewWithTag("day-"+LocalDate.now());
                check(day.getText().toString().endsWith("6,3✓"),"Weekly average");
            });
            screen("year", () -> click("Год"));
            screen("month", () -> click("Месяц"));
            screen("day", () -> {
                TextView day=a.box.findViewWithTag("day-"+LocalDate.now());
                check(day.getText().toString().endsWith("6,3✓"),"Daily mark");
                day.performClick();
                check(find(a.box,"До 7   →   после 2")!=null,"Day detail");
                TextView mean=a.box.findViewWithTag("day-mean");
                check(mean.getText().toString().equals("Средний балл за день · 6,3"),"Daily mean for 2, 7 and 10");
            });
            capture("daymean");
            screen("statistics", () -> click("Динамика тревоги и состояния"));
            mindfulPaths();
            fiveDigits();
            colorDiary();
            screen("words", journal::words);
            screen("collection",()->click("Выбрать тёплые слова"));
            screen("keep words",()->{
                int before=a.entries().length();
                check(a.box.findViewWithTag("favourite-Как хорошо, что ты есть.").performClick(),"No heart");
                check(a.entries().length()==before+1,"Did not save a warm phrase");
            });
            wallpaper();
            screen("joy list", journal::joy);
            screen("therapy", journal::therapy);
            screen("start flow", () -> a.before(0));
            screen("before", () -> { click("7"); click("Начать"); });
            int[] length={0};
            ui(()->length[0]=a.entries().length());
            // The flower redraws continuously. A wait for an idle message queue may
            // outlast the first four seconds on a busy emulator. Read the initial
            // heading in the same main-thread turn as the tap, then follow live ticks.
            stage="breathe";
            ui(()->{
                click("Начать 4–2–4 · 1 мин");
                TextView heading=a.box.findViewWithTag("note-title");
                check(heading!=null && "Вдох".contentEquals(heading.getText()),"The first phase must be inhalation");
            });
            awaitText("Задержка",6000);
            awaitText("Пропустить задержку",1000);
            capture("pause");
            awaitText("Выдох",4500);
            screen("after", () -> click("Завершить"));
            capture("breathingdone");
            ui(()->check(a.box.findViewWithTag("praise-mint")==null,"Companion appeared after breathing"));
            screen("worse", () -> { check(a.box.findViewWithTag("praise")!=null,"Missing kind words");click("8"); click("Хуже"); });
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

    private void singleTap(ArtView view, float x, float y) throws Throwable {
        CountDownLatch delay=new CountDownLatch(1);
        ui(()->{
            check(view.screenX(x)>=0 && view.screenX(x)<view.getWidth()
                    && view.screenY(y)>=0 && view.screenY(y)<view.getHeight(),"Target outside painting viewport");
            artTap(view,x,y);
            view.postDelayed(delay::countDown,android.view.ViewConfiguration.getDoubleTapTimeout()+45L);
        });
        check(delay.await(4,TimeUnit.SECONDS),"No tap callback");
        waitForIdleSync();
    }

    private void awaitPainting(View view) throws Throwable {
        boolean[] ready = {false};
        long until = android.os.SystemClock.uptimeMillis()+6000;
        while(!ready[0] && android.os.SystemClock.uptimeMillis()<until){
            waitForIdleSync();
            ui(()-> ready[0]=view.isAttachedToWindow() && view.isLaidOut()
                && view.getWidth()>0 && view.getHeight()>0 && !view.getRootView().isLayoutRequested());
            if(!ready[0])android.os.SystemClock.sleep(24);
        }
        check(ready[0],"Unmeasured painting");
    }

    private void checkRail(boolean initial){
        View sheet=a.box.findViewWithTag("instruction-sheet");
        View controls=a.getWindow().getDecorView().findViewWithTag("practice-controls");
        int[] point=new int[2];
        controls.getLocationInWindow(point);
        int start=point[1];
        sheet.getLocationInWindow(point);
        int gap=start-point[1]-sheet.getHeight();
        check(controls.getHeight()>=a.dp(47) && gap<=a.dp(19),"Controls too far from the instructions: "+gap);
        if(initial){
            View calendar=a.box.findViewWithTag("ground-calendar");
            calendar.getLocationInWindow(point);
            check(gap>=0 && point[1]>=start+controls.getHeight(),"Start should be above the calendar");
        }else if(a.box.getHeight()<=((View)a.box.getParent()).getHeight()){
            check(gap>=0,"Controls overlap instructions");
        }
    }

    private void checkPaper(){
        ViewGroup sheet=a.box.findViewWithTag("instruction-sheet");
        TextView heading=sheet.findViewWithTag("note-title");
        check(heading.getTop()>=a.dp(52) && sheet.getChildAt(1).getTop()-heading.getBottom()>=a.dp(15),"No separation on sheet");
        check(sheet.getHeight()-sheet.getChildAt(sheet.getChildCount()-1).getBottom()>=a.dp(30),"No lower padding");
        for(int i=0;i<sheet.getChildCount();i++)checkLabel((TextView)sheet.getChildAt(i));
    }

    private void colorTap(ColoringPage page,int index){
        View item=page.getChildAt(index);
        float x=item.getLeft()+item.getWidth()*.5f, y=item.getTop()+item.getHeight()*.5f;
        long t=android.os.SystemClock.uptimeMillis();
        for(int action:new int[]{0,1}){
            android.view.MotionEvent e=android.view.MotionEvent.obtain(t,t+action*24,action,x,y,0);
            try{check(page.dispatchTouchEvent(e),"Colour did not receive tap");}
            finally{e.recycle();}
        }
    }

    private void colorSeries() throws Throwable {
        int[] goals={5,4,3,2,1};
        java.util.Random random=new java.util.Random(728);
        for(int round=0;round<5;round++)for(int seed=0;seed<100;seed++){
            int[] counts=new int[6];
            for(int color:ColoringPage.layoutFor(round,random))counts[color]++;
            check(counts[round]==goals[round] && counts[round==2?0:2]==0,"Ambiguous or missing targets");
        }
        String[] themes={"squares","bows","stars","flowers","butterflies"};
        String[] next={"squares","yellow","pink","green","white"};
        String[] names={"Красный","Жёлтый","Розовый","Зелёный","Белый"};
        for(int p=0;p<5;p++){
            Coloring colors=new Coloring(a);
            screen("drawing "+p,colors::open);
            check(colors.scene==p && colors.total==0,"Drawing rotation");
            int expected=0;
            for(int r=0;r<5;r++){
                int round=r;
                stage="colour "+p+" / "+r;
                awaitText("Поле "+(r+1)+" из 5",5000);
                waitForIdleSync();
                ColoringPage page=colors.page;
                awaitPainting(page);
                check(page.getChildCount()==25 && names[r].equals(ColoringPage.NAMES[r]),"Wrong task");
                java.util.List<Integer> hits=new java.util.ArrayList<>();
                int miss=-1;
                for(int i=0;i<25;i++){
                    if(page.color(i)==r)hits.add(i);
                    else miss=i;
                }
                check(hits.size()==goals[r] && miss>=0,"Target count");
                int motif=p, prior=expected;
                ui(()->{
                    int hero=(a.companions.selected()+motif+round)%4;
                    if(a.companions.selected()>=0)check(a.box.findViewWithTag("colour-guest-"+hero)!=null,"Guest rotation");
                    for(int row=0;row<5;row++){
                        int bees=0;
                        for(int i=row*5;i<row*5+5;i++)if(page.bee(i)){
                            bees++;
                            check(page.color(i)!=round && !page.getChildAt(i).isClickable(),"Blocked target");
                            colorTap(page,i);
                            check(!page.marked(i) && colors.total==prior && colors.tones==prior,"Counted bee");
                        }
                        check(bees==(motif==1?1:0),"Unexpected bee count");
                    }
                });
                if(r==0)capture(themes[p]);
                if(p==0 && r>0)capture(next[r]);
                int wrong=miss,base=expected;
                screen("miss",()->colorTap(page,wrong));
                ui(()->{
                    check(colors.total==base && colors.tones==base,"Miss made a sound");
                    colors.hint();
                });
                screen("first hit",()->colorTap(page,hits.get(0)));
                ui(()->{
                    check(colors.total==base+1 && colors.tones==base+1,"Correct colour missed");
                    colorTap(page,hits.get(0));
                });
                waitForIdleSync();
                ui(()->{
                    check(colors.total==base+1 && colors.tones==base+1,"Duplicate counted");
                    for(int i=1;i<hits.size();i++)page.getChildAt(hits.get(i)).performClick();
                    check(colors.found==goals[round] && colors.total==base+goals[round] && colors.tones==colors.total,
                        "Wrong score or chime count");
                    check((a.box.findViewWithTag("success")!=null)==(round==4),"Praise timing");
                });
                expected+=goals[r];
                if(r!=4){
                    if(p==1 && r==0){android.os.SystemClock.sleep(550);capture("roundwin");}
                    screen("choose next colour",()->{
                        check(a.box.findViewWithTag("round-praise")!=null && page==colors.page,"Round praise disappeared");
                        click("Следующий цвет");
                    });
                    awaitText("Поле "+(r+2)+" из 5",5000);
                    check(page!=colors.page && colors.found==0,"Board not refreshed");
                }
            }
            if(p==0){awaitText("Как ты сейчас?",5000);capture("colordone");}
        }
        Coloring restart=new Coloring(a);
        screen("new drawing cycle",restart::open);
        check(restart.scene==0,"Drawing cycle did not restart");
        screen("muted find",()->{
            View root=a.getWindow().getDecorView();
            find(root,"Звук").performClick();
            int i=0;
            while(restart.page.color(i)!=0)i++;
            restart.page.getChildAt(i).performClick();
            check(restart.total==1 && restart.tones==0,"Mute failed");
            find(root,"Без звука").performClick();
        });
    }

    private void colorDiary() throws Throwable {
        int[] count=new int[1];
        screen("colour session",()->{
            count[0]=a.entries().length();
            a.before(5);
            click("Начать без оценки");
        });
        screen("leave during board change",()->{
            ColoringPage page=a.box.findViewWithTag("color-board");
            for(int i=0;i<25;i++)if(page.color(i)==0)page.getChildAt(i).performClick();
            click("Завершить упражнение");
        });
        android.os.SystemClock.sleep(500);
        screen("optional colour rating",()->{
            check(a.box.findViewWithTag("color-board")==null,"Delayed board over feedback");
            click("Легче");
            JSONArray data=a.entries();
            JSONObject entry=data.getJSONObject(count[0]);
            check(data.length()==count[0]+1 && entry.getString("name").equals("Цвета на картинке")
                && entry.getString("change").equals("Легче"),"Colour journal record");
        });
    }

    private void museum() throws Throwable {
        short[] samples=Chime.preview();
        java.nio.ByteBuffer pcm=java.nio.ByteBuffer.allocate(samples.length*2).order(java.nio.ByteOrder.LITTLE_ENDIAN);
        for(short sample:samples)pcm.putShort(sample);
        check(samples.length==Chime.RATE*9/10,"Jingle duration");
        String encoded=android.util.Base64.encodeToString(pcm.array(),android.util.Base64.NO_WRAP);
        for(int i=0;i<encoded.length();i+=4096){
            Bundle data=new Bundle();
            data.putString("frame_chime",encoded.substring(i,Math.min(encoded.length(),i+4096)));
            sendStatus(2,data);
        }
        colorSeries();
        String[] scenes={"sisters","sea","peach","park","piano"};
        for (int i=0;i<=Details.SETS.length;i++) {
            int which=i%Details.SETS.length;
            Gallery search=new Gallery(a);
            screen("next painting "+which,search::open);
            check(search.painting==which,"Painting rotation");
            if(i==Details.SETS.length)break;
            capture(scenes[i]);
            singleTap(search.view,.55f,.52f);
            check(search.step==0,"Miss counted");
            screen("double tap",()->{
                artTap(search.view,.5f,.5f);artTap(search.view,.5f,.5f);
                check(search.view.zoomLevel()==2f && search.step==0,"Double tap failed");
                artTap(search.view,.5f,.5f);artTap(search.view,.5f,.5f);
                check(search.view.zoomLevel()==1f && search.step==0,"Double tap reset failed");
                click("Увеличить");
            });
            awaitPainting(search.view);
            ui(()->{
                check(search.viewer.isShowing() && search.view.zoomLevel()==2f,"Fullscreen zoom");
                check((search.viewer.getWindow().getAttributes().flags & WindowManager.LayoutParams.FLAG_SECURE)!=0,"Secure picture");
                View root=search.view.getRootView();
                find(root,"+").performClick();
                check(search.view.zoomLevel()==4f,"Magnification");
                find(root,"−").performClick();
                check(search.view.zoomLevel()==2f,"Reduction");
                find(root,"Целиком").performClick();
                check(search.view.zoomLevel()==1f,"Reset");
            });
            for(Details d:Details.SETS[which]){
                int before=search.step;
                screen("show detail "+d.name,()->{search.hint();search.hint();});
                awaitPainting(search.view);
                if(which==0 && before==0)capture("zoom",search.view.getRootView());
                singleTap(search.view,d.x,d.y);
                check(search.step==before+1, "Zoomed target "+d.name);
                if(before==0) {
                    ui(()->find(search.view.getRootView(),"Закрыть").performClick());
                    waitForIdleSync();
                    screen("return to painting",()->check(search.view.getParent()==a.box && search.step==1,"Lost painting"));
                }
            }
            if(i==0)awaitText("Как ты сейчас?",5000);
        }
        // Leave immediately, alternating activities. Their queues are independent.
        for(int visit=1;visit<=5;visit++){
            Coloring colors=new Coloring(a);
            Gallery details=new Gallery(a);
            screen("reopen unfinished colours",colors::open);
            screen("reopen unfinished search",details::open);
            check(colors.scene==visit%5 && details.painting==visit%5,
                "Repeated an unfinished painting or shared a rotation");
        }
    }

    private void fiveDigits() throws Throwable {
        screen("digit entry",()->a.before(14));
        String[] id={""};
        int[] size={0};
        screen("digit session",()->{
            click("7");
            click("Начать");
            JSONArray entries=a.entries();
            size[0]=entries.length();
            JSONObject item=entries.getJSONObject(size[0]-1);
            id[0]=item.getString("session");
            check("Найди цифру".equals(item.getString("name")),"Wrong exercise");
        });
        for(int i=0;i<5;i++){
            int solved=i;
            screen("digit number "+i,()->{
                check(find(a.box,"Найдено "+solved+" из 5")!=null,"Missing counter");
                ViewGroup grid=a.box.findViewWithTag("digit-grid");
                int answer=Integer.parseInt(a.read("digitsLast").split(":")[1]);
                grid.getChildAt((answer+1)%81).performClick();
                check(find(a.box,"Найдено "+solved+" из 5")!=null,"Wrong answer counted");
                grid.getChildAt(answer).performClick();
                grid.getChildAt(answer).performClick();
                check(a.entries().length()==size[0],"Duplicate session");
                if(solved<4){
                    check(find(a.box,"Найдено "+(solved+1)+" из 5")!=null,"Double credit");
                    check(find(a.box,"Как ты сейчас?")==null,"Feedback too soon");
                    click("Ещё одна сетка");
                }
            });
        }
        screen("after fifth finding",()->{
            check(find(a.box,"Как ты сейчас?")!=null && a.box.findViewWithTag("praise")!=null,"No check-in");
            check(find(a.box,"Ещё одна сетка")==null && a.box.findViewWithTag("digit-grid")==null,"Unexpected sixth grid");
            for(String reply:new String[]{"Легче","Без изменений","Хуже","Трудно сказать","Пропустить и вернуться"})
                check(find(a.box,reply)!=null,"Missing check-in option "+reply);
        });
        ui(()->check(a.box.findViewWithTag("praise-mint")!=null,"Missing companion at check-in"));
        capture("five");
        screen("store feedback",()->{
            click("3");click("Легче");
            JSONArray entries=a.entries();
            JSONObject item=entries.getJSONObject(size[0]-1);
            check(entries.length()==size[0] && id[0].equals(item.getString("session")) && !item.getBoolean("started")
                && item.getInt("before")==7 && item.getInt("after")==3 && "Легче".equals(item.getString("change")),
                "Incorrect digit outcome");
        });
        screen("finish early",()->{
            a.before(14);click("Начать без оценки");
            check(find(a.box,"Найдено 0 из 5")!=null,"Counter did not reset");
            click("Завершить упражнение");click("Пропустить и вернуться");
            JSONObject item=a.entries().getJSONObject(size[0]);
            check(item.getInt("after")==-1 && item.getString("change").isEmpty(),"Skip fabricated a rating");
        });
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
            check(a.box.findViewWithTag("success")!=null,"Missing praise");
        });
        capture("praise");
        screen("new digit",()->{
            int last=next.target(), previous=next.position();
            click("Ещё одна сетка");
            check(!next.found() && next.target()!=last && next.position()!=previous,"No new grid");
        });
        screen("persist digit",()->{
            String saved = new Vault(a).read("digitsLast");
            check(saved.equals(next.target()+":"+next.position()),"Last grid not saved");
            a.save("digitsBag","");
            int last=next.target(), prior=next.position();
            for(int round=0;round<2;round++){
                boolean[] seen=new boolean[10];
                for(int visit=0;visit<9;visit++){
                    Digits grid=new Digits(a);
                    grid.open();
                    check(!seen[grid.target()] && grid.target()!=last && grid.position()!=prior,"Repeated digit or position");
                    seen[grid.target()]=true;
                    last=grid.target();
                    prior=grid.position();
                }
            }
        });
    }

    private void wallpaper() throws Throwable {
        screen("open phrase",()->click("Как хорошо, что ты есть."));
        awaitWallpaper("Луг","wallpaper");
        capture("preview");
        screen("export",()->click("Сохранить в галерею"));
        awaitText("Сохранено в галерею",20000);
        android.net.Uri photos=android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI;
        try(android.database.Cursor data=a.getContentResolver().query(photos,
                new String[]{"_id","_size"},"_display_name LIKE ? AND is_pending=0",
                new String[]{"Ryadom-%.png"},null)){
            check(data!=null && data.moveToFirst() && data.getLong(1)>0,"PNG missing from gallery");
            android.net.Uri saved=android.content.ContentUris.withAppendedId(photos,data.getLong(0));
            try(java.io.InputStream in=a.getContentResolver().openInputStream(saved)){
                android.graphics.BitmapFactory.Options meta=new android.graphics.BitmapFactory.Options();
                meta.inJustDecodeBounds=true;
                android.graphics.BitmapFactory.decodeStream(in,null,meta);
                check(meta.outWidth==1080 && meta.outHeight==2340 && "image/png".equals(meta.outMimeType),"Export size or format");
            }
            try(java.io.InputStream in=a.getContentResolver().openInputStream(saved)){
                Bitmap exported=android.graphics.BitmapFactory.decodeStream(in);
                ui(()->{
                    android.widget.ImageView picture=a.box.findViewWithTag("wallpaper");
                    Bitmap shown=((android.graphics.drawable.BitmapDrawable)picture.getDrawable()).getBitmap();
                    check(exported!=null && shown.sameAs(exported),"Gallery file differs from preview");
                });
                exported.recycle();
            }
        }
        screen("second background",()->click("Веточка"));
        awaitWallpaper("Веточка","branch");
        screen("back to phrases",()->{
            a.onBackPressed();
            check(find(a.box,"Как хорошо, что ты есть.")!=null,"Missing previous page");
        });
        ui(()->{
            View phrase=find(a.box,"Как хорошо, что ты есть.");
            check(phrase.isShown() && phrase.getGlobalVisibleRect(new android.graphics.Rect())
                    && phrase.isClickable(),"Phrase not visible or interactive after return");
        });
    }

    private void awaitWallpaper(String title,String image) throws Throwable {
        long until=android.os.SystemClock.uptimeMillis()+16000L;
        Bitmap[] result={null};
        while(result[0]==null && android.os.SystemClock.uptimeMillis()<until){
            ui(()->{
                android.widget.ImageView picture=a.box.findViewWithTag("wallpaper");
                if(picture==null || !picture.getContentDescription().toString().startsWith(title))return;
                Bitmap current=((android.graphics.drawable.BitmapDrawable)picture.getDrawable()).getBitmap();
                check(picture.getContentDescription().toString().contains("«Рядом»"), "Missing brand");
                check(current.getWidth()==1080 && current.getHeight()==2340,"Invalid wallpaper");
                result[0]=current.copy(Bitmap.Config.ARGB_8888,false);
            });
            if(result[0]==null)android.os.SystemClock.sleep(120);
        }
        check(result[0]!=null,"No rendered wallpaper "+title);
        writeImage(image,result[0]);
    }

    private void awaitText(String label, long timeout) throws Throwable {
        stage="wait for "+label;
        long until=android.os.SystemClock.uptimeMillis()+timeout;
        boolean[] seen={false};
        while(android.os.SystemClock.uptimeMillis()<until){
            ui(()->seen[0]=find(a.getWindow().getDecorView(),label)!=null);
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

    private void reopen() {
        MainActivity previous=a;
        Intent launch=new Intent(getTargetContext(),MainActivity.class)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        a=(MainActivity)startActivitySync(launch);
        waitForIdleSync();
        check(a!=previous,"Did not recreate activity");
    }

    private void menu() throws Throwable {
        int[][] rows={{0,3,4},{5,6,14},{7,8,11},{1,2,10},{9,12,13}};
        screen("open practices",()->click("Мне сейчас плохо"));
        ui(()->{
            check(find(a.getWindow().getDecorView(),"Срочная помощь")!=null,"Missing help");
            check("practice-grid".equals(a.box.getTag()),"Unexpected menu");
            int count=0,y=-1;
            for(int[] row:rows){
                int left=-1,top=-1;
                for(int n:row){
                    TextView b=a.box.findViewWithTag("practice-"+MainActivity.IDS[n]);
                    check(b!=null && b.isFocusable() && b.isClickable() && b.getHeight()>=a.dp(48),"Missing tile "+n);
                    check(b.getContentDescription().toString().contains(MainActivity.NAMES[n]),"Missing accessible label");
                    check(b.getCompoundDrawables()[1]!=null,"Missing art");
                    int[] pos=new int[2];
                    b.getLocationInWindow(pos);
                    if(top<0)top=pos[1];
                    check(pos[1]==top && pos[0]>left && top>y,"Wrong tile position "+n);
                    checkLabel(b);
                    left=pos[0]+b.getWidth();
                    count++;
                }
                y=top;
            }
            check(count==15,"Wrong number of practices");
            check(a.box.getChildAt(a.box.getChildCount()-1)==find(a.box,"Не хочу делать упражнения"),"Last resort moved");
        });
        capture("menu");
        screen("scroll menu",()->((android.widget.ScrollView)a.box.getParent()).scrollTo(0,a.box.getHeight()));
        capture("choices");
        for(int[] group:rows)for(int n:group){
            screen("practice route "+n,()->{
                check(a.box.findViewWithTag("practice-"+MainActivity.IDS[n]).performClick(),"Unreachable tile");
                check(find(a.box,MainActivity.NAMES[n])!=null && find(a.box,"Начать без оценки")!=null,"Mismatched practice");
                a.onBackPressed();
                check("practice-grid".equals(a.box.getTag()),"Wrong destination on Back");
            });
        }
        screen("narrow window and larger text",()->{
            for(int i=0;i<a.box.getChildCount();i++){
                if(!(a.box.getChildAt(i) instanceof PracticeMenu.Tiles))continue;
                ViewGroup group=(ViewGroup)a.box.getChildAt(i);
                for(int n=0;n<group.getChildCount();n++)((TextView)group.getChildAt(n)).setTextSize(21);
                group.getLayoutParams().width=a.dp(282);
                group.requestLayout();
            }
        });
        ui(()->{
            for(int[] row:rows)for(int n:row){
                TextView tile=a.box.findViewWithTag("practice-"+MainActivity.IDS[n]);
                check(tile.getWidth()>=a.dp(130) && tile.getRight()<=a.dp(282),"Large text columns");
                checkLabel(tile);
            }
            check(a.entries().length()==0,"Browsing created a practice entry");
        });
        screen("home from menu",a::onBackPressed);
    }

    private void checkLabel(TextView b){
        android.text.Layout text=b.getLayout();
        int last=text.getLineCount()-1;
        check(last>=0 && text.getLineEnd(last)==b.getText().length()
            && text.getEllipsisCount(last)==0 && text.getHeight()+b.getCompoundPaddingTop()
            +b.getCompoundPaddingBottom()<=b.getHeight(),"Clipped label "+b.getText());
    }

    private void music() throws Throwable {
        screen("music off initially",()->{
            check(!a.music.playing(),"Music must be opt-in");
            boolean voice=a.soundEnabled();
            View control=a.getWindow().getDecorView().findViewWithTag("music");
            check("Включить музыку".contentEquals(control.getContentDescription()),"Music control label");
            control.performClick();
            check(a.soundEnabled()==voice && "on".equals(a.read("music.enabled")),"Independent switches");
            click("Мне сейчас плохо");
        });
        awaitPlayback(true);
        screen("music during navigation",()->{
            View control=a.getWindow().getDecorView().findViewWithTag("music");
            check(control.isSelected() && a.music.playing(),"No background music across pages");
            a.music.suspend();
        });
        awaitPlayback(false);
        ui(a.music::resume);
        awaitPlayback(true);
        reopen();
        awaitPlayback(true);
        screen("music across launches",()->{
            View control=a.getWindow().getDecorView().findViewWithTag("music");
            check(control.isSelected() && a.music.playing(),"Lost music setting");
            control.performClick();
            check(!control.isSelected() && "off".equals(a.read("music.enabled")),"Cannot mute music");
            check(a.entries().length()==0,"Music created journal entry");
        });
        awaitPlayback(false);
        // Model reopening on the speaker after the headphones used last time were removed.
        ui(()->a.save("music.enabled","headset"));
        reopen();
        awaitPlayback(false);
        ui(()->check("off".equals(a.read("music.enabled")),"Music restarted on the speaker"));
    }

    private void awaitPlayback(boolean expected) throws Throwable {
        boolean[] ready={false};
        long until=android.os.SystemClock.uptimeMillis()+3500;
        while(!ready[0] && android.os.SystemClock.uptimeMillis()<until){
            ui(()->ready[0]=a.music.playing()==expected);
            if(!ready[0])android.os.SystemClock.sleep(40);
        }
        check(ready[0],expected?"No music after start":"Music not paused");
    }

    private void dragFriend(int corner){
        View friend=a.box.findViewWithTag("home-snail");
        int[] pos=new int[2];friend.getLocationOnScreen(pos);
        View scroll=(View)a.box.getParent();
        int[] anchor=new int[2];scroll.getLocationOnScreen(anchor);
        float startX=friend.getWidth()/2f,startY=friend.getHeight()/2f;
        float destX=anchor[0]+scroll.getWidth()*(corner%2==0?.17f:.83f);
        float destY=anchor[1]+scroll.getHeight()*(corner<2?.18f:.86f);
        long now=android.os.SystemClock.uptimeMillis();
        for(int i=0;i<3;i++){
            int action=i==0?0:i==1?2:1;
            android.view.MotionEvent e=android.view.MotionEvent.obtain(now,now+40*i,action,
                i==0?pos[0]+startX:destX,i==0?pos[1]+startY:destY,0);
            e.offsetLocation(-pos[0],-pos[1]);
            try{check(friend.dispatchTouchEvent(e),"Drag failed");}finally{e.recycle();}
        }
    }

    private void checkSurfaces(){
        // Check the actual composited pixels on a density-independent design surface.
        Together demo=new Together(a,"water");
        Bitmap canvas=Bitmap.createBitmap(320,210,Bitmap.Config.ARGB_8888);
        canvas.setDensity(Bitmap.DENSITY_NONE);
        Canvas out=new Canvas(canvas);
        canvas.eraseColor(0xfffaf4dd);
        demo.drawScene(out,0,"water",0,false);
        // The entire eye area is clear of the tap. The basin lies below the hands.
        int rim=canvas.getPixel(146,188);
        check(android.graphics.Color.green(rim)>android.graphics.Color.red(rim)+5,"Basin missing below stream");
        int green=0;
        for(int x=164;x<220;x++) for(int y=71;y<94;y++){
            int col=canvas.getPixel(x,y);
            if(android.graphics.Color.green(col)>android.graphics.Color.blue(col)+55)green++;
        }
        check(green>600,"Faucet covers Mint");
        canvas.eraseColor(0xfffaf4dd);
        demo.drawScene(out,0,"support",0,false);
        for(int x:new int[]{93,160,227}){
            int mat=canvas.getPixel(x,188);
            check(android.graphics.Color.red(mat)>android.graphics.Color.blue(mat)+42,"Mat not under feet");
        }
        canvas.recycle();
    }

    private void motionPreview() throws Throwable {
        ui(this::checkSurfaces);
        Bitmap feelings=Bitmap.createBitmap(900,660,Bitmap.Config.ARGB_8888);
        ui(()->{
            String[] labels={"Гнев","Стыд","Грусть","Страх","Радость","Вина"};
            Canvas c=new Canvas(feelings);
            c.drawColor(0xfffaf3e5);
            android.graphics.Paint text=new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
            text.setColor(0xff3f502e);
            text.setTextAlign(android.graphics.Paint.Align.CENTER);
            text.setTextSize(32);
            for(int n=0;n<6;n++){
                c.save();c.translate((n%3)*300,330*(n/3));
                a.art.get((n+5)%4).draw(c,300,270,.1f,n);
                c.drawText(labels[n],150,301,text);
                c.restore();
            }
        });
        writeImage("expressions",feelings);
        String[] scenes={"tea","hug","smell","listen"};
        int[] heroes={3,0,2,1};
        int[] backgrounds={0xfff8ead8,0xffe6ebd9,0xfff1e7d2,0xfff4e0d4};
        for(int i=0;i<40;i++){
            float phase=(float)(2*Math.PI*i/40);
            Bitmap frame=Bitmap.createBitmap(512,336,Bitmap.Config.ARGB_8888);
            ui(()->{
                Canvas c=new Canvas(frame);
                c.scale(.8f,.8f);
                Together demo=new Together(a,"tea");
                for(int n=0;n<4;n++){
                    c.save();c.translate(n%2*320,n/2*210);
                    c.clipRect(0,0,320,210);c.drawColor(backgrounds[n]);
                    demo.drawScene(c,heroes[n],scenes[n],phase,false);
                    c.restore();
                }
            });
            writeImage("motion"+i,frame);
            Bitmap demo=Bitmap.createBitmap(576,336,Bitmap.Config.ARGB_8888);
            Canvas action=new Canvas(demo);action.drawColor(0xfff7f0dc);action.scale(.8f,.8f);
            Bitmap muscles=Bitmap.createBitmap(480,336,Bitmap.Config.ARGB_8888);
            Canvas body=new Canvas(muscles);body.drawColor(0xffecf3dc);body.scale(.8f,.8f);
            for(int n=0;n<6;n++){
                body.save();body.translate(n%3*200-60,n/3*210);
                Muscle.draw(body,a,n,i<20,(i%20)*.15f);
                body.restore();
                if(n==5)continue;
                action.save();
                action.translate(n%3*240-40+(n>=3?120:0),n/3*210);
                switch(n){
                    case 0 -> Squat.draw(action,i*.125f);
                    case 1 -> Squat.jump(action,i*.1f);
                    case 2 -> Squat.walk(action,i*.12f);
                    case 3 -> Squat.run(action,i*.12f);
                    case 4 -> Squat.stretch(action,i*.2f);
                }
                action.restore();
            }
            if(i==10){
                Bitmap poses=muscles.copy(Bitmap.Config.ARGB_8888,false);
                writeImage("poses",poses);
            }
            writeImage("movement"+i,demo);
            writeImage("muscles"+i,muscles);
            Bitmap flower=Bitmap.createBitmap(196,196,Bitmap.Config.ARGB_8888);
            Canvas bloom=new Canvas(flower);bloom.drawColor(0xffe8edd9);
            GroundClock.daisy(bloom,98,98,90,i*.15f);
            writeImage("daisy"+i,flower);
        }
    }

    private void mindfulPaths() throws Throwable {
        screen("selected contact",()->{
            a.start(13);
            click("Контакт с кем-то");click("Дальше");
            click("Поговорить с близким");click("Дальше");
            check(find(a.box,"Написать сообщение")!=null && find(a.box,"Позвонить")!=null,"Missing contact actions");
            check(find(a.box,"Взять чашку")==null && find(a.box,"Найти песню")==null,"Unrelated advice");
        });
        capture("contact");
        screen("change to tea",()->{
            a.onBackPressed();a.onBackPressed();
            click("Тепло");click("Дальше");click("Приготовить чай");click("Дальше");
            check(find(a.box,"Взять чашку")!=null && find(a.box,"Позвонить")==null,"Old contact branch");
        });
        screen("warm support",()->{click("Взять чашку");click("Дальше");});
        capture("warmth");
        screen("open emotions",()->{
            a.start(9);
            check(find(a.box,"Когда хочется себя ругать")==null,"Unsolicited self-judgment");
            for(int i=0;i<5;i++)check(a.box.findViewWithTag("feeling-"+i)!=null,"Emotion missing");
        });
        capture("feelings");
        screen("unnamed feeling",()->{
            int n=a.entries().length();
            click("Пока не знаю");click("Дальше");
            check(a.box.findViewWithTag("feeling-support")!=null && find(a.box,"К вопросам")==null,"Unnamed feeling");
            click("К описанию");
            ((TextView)a.box.findViewWithTag("feeling-detail")).setText("Пока не понимаю");
            click("Дальше");
            check(find(a.box,"Сохранить для психолога")!=null && a.entries().length()==n,"No consent");
            click("Выбрать другое чувство");
        });
        for(String name:new String[]{"Гнев","Стыд","Грусть","Радость","Вина","Страх"}){
            screen("feeling "+name,()->{
                if(name.equals("Вина")){click("Стыд");click("Мне ближе чувство вины");}
                else click(name);
                TextView description=a.box.findViewWithTag("feeling-detail");
                check(description!=null && description.length()==0,"Unrelated feeling");
                if(name.equals("Страх"))description.setText("Ужас, тревога и паника");
            });
            if(name.equals("Страх"))capture("fear");
            screen("support "+name,()->{
                int n=a.entries().length();
                click("Дальше");
                check(a.box.findViewWithTag("feeling-support")!=null && a.box.findViewWithTag("feeling-question-0")==null,"Support missing");
                check(a.entries().length()==n,"Premature save");
            });
            if(name.equals("Гнев")){
                capture("anger");
                screen("optional private reflection",()->{
                    click("Взять паузу");
                    TextView edit=a.box.findViewWithTag("feeling-reflection");
                    check(edit!=null && !a.box.findViewWithTag("keep-reflection").isEnabled(),"Missing optional reflection");
                    edit.setText("Можно ответить чуть позже.");
                    click("К поддержке");click("Взять паузу");
                    check(find(a.box,"Можно ответить чуть позже.")!=null,"Missing draft");
                    JSONArray all=a.entries();
                    check(!all.getJSONObject(all.length()-1).has("reflections"),"Saved a private draft automatically");
                });
                capture("angernote");
                screen("save and update same practice",()->{
                    int count=a.entries().length();
                    click("Сохранить в дневник");
                    check(!a.box.findViewWithTag("keep-reflection").isEnabled(),"Can duplicate note");
                    ((TextView)a.box.findViewWithTag("feeling-reflection")).setText("Сначала сделаю паузу.");
                    click("Обновить заметку");
                    JSONArray all=a.entries();
                    JSONObject item=all.getJSONObject(count-1);
                    JSONObject thoughts=item.getJSONObject("reflections");
                    check(all.length()==count && item.optBoolean("started") && thoughts.length()==1 &&
                          thoughts.getString("Гнев · Взять паузу").equals("Сначала сделаю паузу."),"Note changed the session");
                    click("К поддержке");
                });
            }
            if(name.equals("Грусть"))capture("fearsad");
            if(name.equals("Страх")){
                capture("feelinghelp");
                screen("support contact",()->{
                    click("Попросить побыть рядом");
                    check(find(a.box,"Написать сообщение")!=null && find(a.box,"Позвонить")!=null,"No message or call");
                });
                capture("fearsos");
                screen("support action",()->{click("К поддержке");click("Почувствовать опору");});
                capture("feelingstep");
                screen("back to support",()->{
                    click("К поддержке");a.onBackPressed();
                    check(find(a.box,"Ужас, тревога и паника")!=null,"Feeling draft lost");
                    click("Дальше");
                });
            }
            screen("questions "+name,()->{
                click("К вопросам");
                check(find(a.box,name)!=null && a.box.findViewWithTag("feeling-question-0")!=null,"Wrong route");
                if(!name.equals("Страх"))click("Выбрать другое чувство");
            });
        }
        capture("questions");
        screen("private description",()->{
            int n=a.entries().length();
            click("Сохранить для психолога");
            JSONArray notes=a.entries();
            String body=notes.getJSONObject(n).getString("note");
            check(notes.length()==n+1 && body.contains("Страх") && body.contains("Ужас, тревога и паника") &&
                !body.contains("Вина"),"Saved wrong emotion");
        });
    }

    private void companionChoice() throws Throwable {
        String key="companion.v1";
        String[] ids={"mint","ember","daisy","snail"};
        screen("first choice",()->{
            check((a.getWindow().getAttributes().flags & WindowManager.LayoutParams.FLAG_SECURE)!=0,"Chooser not secure");
            check(find(a.box,"Пропустить")!=null && find(a.box,"Мне сейчас плохо")!=null,"Missing bypass");
            check(find(a.getWindow().getDecorView(),"Срочная помощь")!=null,"Help unreachable");
            for(String id:ids)check(a.box.findViewWithTag("pick-"+id)!=null,"Missing "+id);
        });
        capture("companions");
        screen("choose mint",()->{
            check(a.box.findViewWithTag("pick-mint").performClick(),"Mint not selectable");
            check("mint".equals(new Vault(a).read(key)) && a.box.findViewWithTag("home-mint")!=null,"Initial choice");
        });
        screen("open picker tab",()->{
            click("Кто рядом");
            check(a.box.findViewWithTag("pick-mint").isSelected(),"Current choice not marked");
        });
        capture("switch");
        screen("cancel changing",()->{
            a.onBackPressed();
            check(a.box.findViewWithTag("home-mint")!=null,"Back changed companion");
        });
        for(int i=1;i<ids.length;i++){
            int index=i;
            screen("select "+ids[i],()->{
                check(a.box.findViewWithTag("home-"+ids[index-1]).performClick(),"Portrait shortcut");
                check(a.box.findViewWithTag("pick-"+ids[index]).performClick(),"Pick character");
                check(ids[index].equals(new Vault(a).read(key)) && a.box.findViewWithTag("home-"+ids[index])!=null,
                    "Character change not saved");
            });
            if(i==1)capture("ember");
            if(i==2)capture("daisy");
        }
        reopen();
        screen("reopen with snail",()->{
            check(a.box.findViewWithTag("home-snail")!=null,"Did not restore companion on restart");
            check(a.entries().length()==0,"Picking a companion created a journal entry");
        });
        capture("snail");
        for(int corner:new int[]{0,3,2,1}){
            int dock=corner;
            screen("drag to corner "+dock,()->dragFriend(dock));
            awaitPainting(a.box.findViewWithTag("home-snail"));
            ui(()->{
                View friend=a.box.findViewWithTag("home-snail");
                check(a.read("companion.corner").equals(""+dock),"Corner not saved");
                ViewGroup parent=(ViewGroup)friend.getParent();
                check(parent.indexOfChild(friend)==dock%2,"Dock side");
                check((find(parent,"Моё пространство   ›")!=null)==(dock>1),"Dock row");
                android.graphics.Rect r=new android.graphics.Rect(),button=new android.graphics.Rect();
                check(friend.getGlobalVisibleRect(r),"Missing companion");
                if(find(a.box,"Мне сейчас плохо").getGlobalVisibleRect(button))
                    check(!android.graphics.Rect.intersects(button,r),"Companion over help");
            });
            if(dock==2){
                capture("corner");
                reopen();
                ui(()->check(((ViewGroup)a.box.findViewWithTag("home-snail").getParent()).getChildAt(0)
                    ==a.box.findViewWithTag("home-snail") && a.read("companion.corner").equals("2"),"Lost corner"));
            }
        }
        screen("cool hands",()->{new Practice(a).open("senses");click("Прохлада");});
        capture("cool");
        screen("open the blanket",()->{new Practice(a).open("senses");click("Тепло пледа");});
        capture("blanket");
        screen("sipping",()->click("Дальше"));
        capture("sip");
        screen("smelling",()->click("Дальше"));
        ui(()->checkRail(false));
        capture("scent");
        for(String shot:new String[]{"sound","feet","touch"}){screen(shot,()->click("Дальше"));capture(shot);}
        screen("a drink for two",()->{new Practice(a).open("joy");click("2 мин · Налить любимый напиток и согреть ладони");});
        capture("teatime");
        screen("pause shared action",()->click("Приостановить"));
        awaitText("Пауза",2000);
        screen("finish shared action",()->{click("Продолжить");click("Готово");});
        screen("home again",a::home);
        stage="motion preview";
        Log.i("RyadomTest", stage);
        motionPreview();
        screen("turn off",()->{
            click("Кто рядом");
            click("Без персонажа");
            check("none".equals(a.read(key)) && a.box.findViewWithTag("home-snail")==null,"Did not hide companion");
            // Exercise the fresh-launch skip path without touching any personal data.
            a.save(key,"");
        });
        reopen();
        screen("skip",()->{
            click("Пропустить");
            check("none".equals(a.read(key)),"Skip not persisted");
        });
        reopen();
        screen("reopen after skip",()->{
            check(find(a.box,"Пропустить")==null && find(a.box,"Кто рядом")!=null,"Repeated onboarding");
            click("Моё пространство   ›");
            View item=find(a.box,"Кто рядом");
            check(((View)item.getParent().getParent()).performClick(),"Space shortcut");
            check(a.box.findViewWithTag("pick-mint").performClick(),"Could not choose after skip");
            check(a.entries().length()==0,"Character settings modified journal");
        });
    }

    private void capture(String name) throws Throwable {capture(name,null);}
    private void capture(String name, View root) throws Throwable {
        Bitmap[] frame = new Bitmap[1];
        ui(() -> {
            View decor = root==null ? a.getWindow().getDecorView() : root;
            frame[0] = Bitmap.createBitmap(decor.getWidth(), decor.getHeight(), Bitmap.Config.ARGB_8888);
            decor.draw(new Canvas(frame[0]));
        });
        writeImage(name,frame[0]);
    }

    private void writeImage(String name, Bitmap bitmap) throws Exception {
        try (ByteArrayOutputStream stream = new ByteArrayOutputStream()) {
            check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream), "Image write failed");
            String encoded = android.util.Base64.encodeToString(stream.toByteArray(),android.util.Base64.NO_WRAP);
            for(int offset=0;offset<encoded.length();offset+=4096){
                Bundle image=new Bundle();
                image.putString("frame_"+name,encoded.substring(offset,Math.min(encoded.length(),offset+4096)));
                sendStatus(2,image);
            }
        } finally {
            bitmap.recycle();
        }
    }

    private void click(String label) {
        View target = find(a.box, label);
        if(target==null)target=find(a.getWindow().getDecorView(),label);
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
        Log.i("RyadomTest", name);
        ui(() -> {
            transition.run();
            a.getWindow().getDecorView().requestLayout();
        });
        // A callback registered on a recycled view can miss the layout entirely.
        // Look at the current page on the UI thread after traversal has completed.
        long until = android.os.SystemClock.uptimeMillis() + 15000L;
        boolean[] ready = {false};
        while(!ready[0] && android.os.SystemClock.uptimeMillis()<until){
            waitForIdleSync();
            ui(() -> ready[0] = a.box.isAttachedToWindow() && a.box.isShown()
                    && a.box.getGlobalVisibleRect(new android.graphics.Rect()) && a.box.getChildCount()>0
                    && a.box.getWidth()>0 && a.box.getHeight()>0);
            if(!ready[0])android.os.SystemClock.sleep(24);
        }
        check(ready[0], "Page did not finish layout at "+name);
        waitForIdleSync();
        ui(() -> check(a.box.getChildCount() > 0 && a.box.getWidth() > 0 && a.box.getHeight() > 0,
                "Empty page "+a.box.getChildCount()+" / "+a.box.getWidth()+" x "+a.box.getHeight()));
    }

    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }
}
