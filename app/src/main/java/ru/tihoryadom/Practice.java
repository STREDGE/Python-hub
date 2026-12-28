package ru.tihoryadom;

import android.animation.ValueAnimator;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.SeekBar;
import android.widget.TextView;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Locale;

/** Guided sessions use one monotonic clock for speech, captions and motion. */
final class Practice {
    private final MainActivity a;
    private static final String[] MOVES = {
        "Приседание", "Прыжки на месте", "Шаг на месте", "Лёгкий бег", "Потягивание"
    };
    private static final String[] MOVE_GUIDES = {
        "Оставь всю стопу на полу. Отведи таз немного назад и согни колени в сторону носков. Плавно выпрямись. При боли остановись.",
        "Скрести руки и положи ладони на противоположные плечи. Слегка подпрыгни и мягко приземлись, сгибая колени. Можно просто подняться на носки.",
        "Переноси вес с одной стопы на другую. Можно шагать сидя. Дыши свободно.",
        "Если тебе удобно, легко побегай на месте. Мягко ставь стопы. Можно перейти на шаг.",
        "Плавно тянись одной рукой вверх и чуть в сторону. Вернись в центр и смени руку."
    };
    private static final String[] SENSES = {
        "Прохлада", "Тепло пледа", "Вкус", "Запах", "Звук", "Опора", "Фактура"
    };
    private static final String[] SENSE_GUIDES = {
        "Попробуй подержать ладони под прохладной водой. Как меняется ощущение на коже?",
        "Если хочется, накинь плед или обними себя. Где чувствуется тепло?",
        "Сделай маленький глоток воды или знакомого напитка. Что остаётся на языке?",
        "Заметь приятный запах. Дыши как обычно. На что он похож?",
        "Найди один близкий звук, затем один далёкий. К какому хочется прислушаться?",
        "Почувствуй, как стопы опираются на пол. Можно стоять или сидеть.",
        "Коснись ладонью ткани или края стола. Поверхность гладкая или шершавая, тёплая или прохладная?"
    };
    private static final String[] ZONES = {"Кисти", "Плечи", "Лицо", "Живот", "Бёдра", "Стопы"};
    private static final String[] TENSE = {
        "Слегка сожми пальцы в кулаки.", "Чуть приподними плечи.",
        "Немного наморщи лоб.", "Слегка напряги живот. Дыши свободно.",
        "Чуть напряги мышцы бёдер.", "Слегка согни пальцы ног."
    };
    private static final String[] REST = {
        "Раскрой ладони. Заметь, что чувствуют пальцы.", "Отпусти плечи. Дай им опуститься.",
        "Расслабь лоб и челюсть.", "Отпусти живот. Позволь ему двигаться в такт дыханию.",
        "Отпусти напряжение. Почувствуй опору под бёдрами.", "Расслабь стопы. Заметь ощущения во всём теле."
    };

    Practice(MainActivity activity) {
        a = activity;
    }

    void open(String id) {
        switch (id) {
            case "breath":
                a.page("Дыхание", a::choose);
                Guide.note(a,"В своём ритме","Вдох на четыре счёта, задержка на два и выдох на четыре. Следи за цветком и слушай счёт.");
                a.card("Дыши без усилия. Если задержка некомфортна, сразу выдыхай. При головокружении остановись и дыши как обычно.");
                a.button("Начать 4–2–4 · 1 мин", () -> breathe(true));
                a.soft("Без задержки · 48 с", () -> breathe(false));
                break;
            case "move":
                a.practicePage("Движение", a::choose, "walk");
                Guide.note(a,null,"Выбери одно движение или короткую серию. Убедись, что рядом достаточно места. Двигайся в своём темпе. При боли, одышке или головокружении остановись.");
                a.button("Все пять движений · 2 мин 30 с", () -> move(-1));
                for (int i = 0; i < MOVES.length; i++) {
                    int choice = i;
                    a.soft(MOVES[i] + " · 30 с", () -> move(choice));
                }
                break;
            case "body":
                a.practicePage("Расслабление тела", a::choose, "rest");
                Guide.note(a,"Практика по Джекобсону","Сядь или ляг с опорой. На несколько секунд чуть напряги подсвеченную зону, затем отпусти. Заметь разницу. Дыши свободно.");
                a.card("Болезненные места пропускай. Можно просто направлять внимание по телу без напряжения.");
                a.button("Коротко · 1 мин", () -> body(1));
                a.soft("Спокойно · 3 мин", () -> body(3));
                a.soft("Два круга · 7 мин", () -> body(7));
                break;
            case "senses":
                a.practicePage("Здесь и сейчас", a::choose, "care");
                Guide.note(a,null,"Обрати внимание на одно ощущение за раз. Можно выбрать любой шаг, пропустить остальные или закончить в любой момент.");
                for (int i = 0; i < SENSES.length; i++) {
                    int start = i;
                    a.soft(SENSES[i], () -> senses(start));
                }
                break;
            case "joy":
                joys();
                break;
            default:
                a.choose();
        }
    }

    private static final class Step {
        final String title, guide;
        final int seconds, pose;
        Step(String title, String guide, int seconds, int pose) {
            this.title = title;
            this.guide = guide;
            this.seconds = seconds;
            this.pose = pose;
        }
    }

    private void breathe(boolean hold) {
        Session s = new Session("breath", "Дыхание");
        for (int i = 0; i < 6; i++) {
            s.steps.add(new Step("Вдох", "Мягко вдохни, без усилия.", 4, 0));
            if (hold) s.steps.add(new Step("Задержка", "Если удобно, на два счёта. Можно выдохнуть сразу.", 2, 1));
            s.steps.add(new Step("Выдох", "Спокойно отпусти воздух.", 4, 2));
        }
        s.start();
    }

    private void move(int choice) {
        Session s = new Session("move", "Движение");
        for (int i = 0; i < MOVES.length; i++) {
            if (choice == -1 || choice == i) s.steps.add(new Step(MOVES[i], MOVE_GUIDES[i], 30, i));
        }
        s.start();
    }

    private void body(int minutes) {
        Session s = new Session("body", "Расслабление тела");
        int rounds = minutes == 7 ? 2 : 1;
        int interval = minutes * 60 / (rounds * ZONES.length);
        for (int round = 0; round < rounds; round++) {
            for (int i = 0; i < ZONES.length; i++) {
                s.steps.add(new Step(ZONES[i] + " · напряжение", TENSE[i], 4, i));
                s.steps.add(new Step(ZONES[i] + " · отдых", REST[i], interval - 4, i));
            }
        }
        s.start();
    }

    private void senses(int from) {
        Session s = new Session("senses", "Здесь и сейчас");
        for (int i = from; i < SENSES.length; i++) s.steps.add(new Step(SENSES[i], SENSE_GUIDES[i], 0, i));
        s.start();
    }

    private void joys() {
        a.practicePage("Маленькие шаги", a::choose, "care");
        Guide.note(a,null,"Что сейчас по силам? Достаточно одного маленького действия. Можно закончить раньше.");
        String[] ideas = {
            "Посмотреть в окно и найти красивый цвет",
            "Налить любимый напиток и согреть ладони",
            "Послушать любимую песню",
            "Порисовать линии и маленькие узоры",
            "Немного пройтись там, где приятно"
        };
        for (int i = 0; i < ideas.length; i++) {
            int m = i + 1;
            String idea = ideas[i];
            a.soft(m + " мин · " + idea, () -> joy(idea, m, m-1));
        }
        a.heading("Своя идея");
        EditText action = a.input("Что хочется сделать?");
        SeekBar duration = new SeekBar(a);
        duration.setContentDescription("Продолжительность в минутах");
        duration.setMin(1);
        duration.setMax(5);
        duration.setProgress(1);
        a.add(duration, 48);
        Button begin = a.button("Начать · 1 мин", () -> {
            String idea = action.getText().toString().trim();
            if (idea.isEmpty()) action.setError("Напиши свою идею или выбери готовую.");
            else joy(idea, duration.getProgress(), 5);
        });
        duration.setOnSeekBarChangeListener(new Slider(n -> begin.setText("Начать · " + n + " мин")));
    }

    private void joy(String action, int minutes, int pose) {
        Session s = new Session("joy", "Время для себя");
        s.steps.add(new Step("Моя маленькая радость", action, minutes * 60, pose));
        s.start();
    }

    private static final class Slider implements SeekBar.OnSeekBarChangeListener {
        private final java.util.function.IntConsumer listener;
        Slider(java.util.function.IntConsumer listener) { this.listener = listener; }
        public void onProgressChanged(SeekBar bar, int n, boolean user) { listener.accept(n); }
        public void onStartTrackingTouch(SeekBar bar) {}
        public void onStopTrackingTouch(SeekBar bar) {}
    }

    private void reflect(String action) {
        a.practicePage("Копилка радостей", a::choose, "write");
        a.companions.praise("Как здорово, что нашлось немного времени для себя.",true);
        a.card(action);
        a.heading("Сколько было удовольствия?");
        a.text("0 — совсем не было, 10 — очень приятно. Можно оставить без оценки.");
        SeekBar score = new SeekBar(a);
        score.setMax(10);
        score.setProgress(5);
        score.setContentDescription("Удовольствие от 0 до 10");
        a.add(score, 48);
        android.widget.CheckBox rated = new android.widget.CheckBox(a);
        rated.setText("Сохранить оценку 5 из 10");
        rated.setTextColor(0xff273d2d);
        rated.setMinHeight(a.dp(48));
        a.box.addView(rated);
        score.setOnSeekBarChangeListener(new Slider(n -> {
            rated.setText("Сохранить оценку " + n + " из 10");
            rated.setChecked(true);
        }));
        EditText note = a.input("Что удалось заметить?");
        EditText next = a.input("Что хочется повторить в другой раз?");
        a.button("Сохранить в копилку", () -> {
            try {
                JSONObject entry = new JSONObject();
                entry.put("type", "joy");
                entry.put("action", action);
                entry.put("pleasure", rated.isChecked() ? score.getProgress() : -1);
                entry.put("note", note.getText().toString().trim());
                entry.put("next", next.getText().toString().trim());
                a.record(entry);
                a.finishExercise();
            } catch (JSONException ex) {
                note.setError("Не удалось сохранить. Попробуй ещё раз.");
            }
        });
        a.soft("Завершить без записи", a::finishExercise);
    }

    private final class Session {
        final String id, name;
        final ArrayList<Step> steps = new ArrayList<>();
        final boolean breathing, relaxing, manual;
        TextView heading, caption, status;
        Button pause, next;
        Illustration image;
        long startMs, position;
        int index, lastSecond = -1, generation;
        boolean paused, done;

        Session(String id, String name) {
            this.id = id;
            this.name = name;
            breathing = id.equals("breath");
            relaxing = id.equals("body");
            manual = id.equals("senses");
        }

        Step current() { return steps.get(index); }

        void start() {
            a.page(name, () -> open(id));
            status = a.text("");
            status.setGravity(Gravity.CENTER);
            image = new Illustration(this);
            boolean shared = a.companions.current()!=null;
            image.setTag("guided-scene");
            // Keep the controls next to the note without shrinking its type.
            int height=a.getResources().getConfiguration().screenHeightDp;
            int sceneHeight=Math.max(138,Math.min(206,Math.round(height*.21f)));
            int clockHeight=Math.max(158,Math.min(200,Math.round(height*.235f)));
            a.add(image, id.equals("joy") || manual ? shared ? sceneHeight : 126 : clockHeight);
            caption = Guide.note(a,"","");
            heading = a.box.findViewWithTag("note-title");
            pause = a.button("Приостановить", this::toggle);
            next = a.soft("", this::advance);
            Button repeat=a.soft("Повторить подсказку",()->a.say(paused?"Пауза":current().guide));
            Button exit=a.soft("Выйти из практики", () -> {
                if(id.equals("move") || breathing) end(); else a.choose();
            });
            Guide.rail(a,next,pause,repeat,exit);
            a.onLeave(this::freeze);
            beginStep();
        }

        void beginStep() {
            Step p = current();
            lastSecond = -1;
            position = 0;
            startMs = SystemClock.elapsedRealtime();
            heading.setText(p.title);
            caption.setText(p.guide);
            if (breathing) next.setText(p.pose == 1 ? "Пропустить задержку" : "Завершить");
            else if (relaxing) next.setText("Пропустить зону");
            else if (id.equals("joy")) next.setText("Готово");
            else next.setText(index + 1 == steps.size() ? "Завершить" : "Дальше");
            tick(++generation, true);
        }

        long elapsed() {
            return paused ? position : SystemClock.elapsedRealtime() - startMs;
        }

        void tick(int token, boolean first) {
            if (done || paused || generation != token) return;
            Step p = current();
            long time = elapsed();
            if (!manual && time >= p.seconds * 1000L) {
                if (++index == steps.size()) end();
                else beginStep();
                return;
            }
            int second = (int) (time / 1000);
            if (second != lastSecond) {
                lastSecond = second;
                String label;
                if (breathing) {
                    int cycle = index / (steps.size() / 6) + 1;
                    label = "Круг " + cycle + " из 6  ·  " + (second + 1) + " из " + p.seconds;
                    String[] words = {p.pose==1 ? "Пауза, раз" : p.title + ", раз", "Два", "Три", "Четыре"};
                    a.say(words[second]);
                } else if (manual) {
                    label = "Ощущение " + (p.pose + 1) + " из " + SENSES.length;
                } else {
                    int remaining = p.seconds - second;
                    for (int i = index + 1; i < steps.size(); i++) remaining += steps.get(i).seconds;
                    label = String.format(Locale.ROOT, "%d:%02d", remaining / 60, remaining % 60);
                    if (steps.size() > 1) label += "  ·  Шаг " + (index + 1) + " из " + steps.size();
                }
                status.setText(label);
            }
            if (first && !breathing) a.say(id.equals("joy") ? "Эти минуты для тебя. Можно просто заметить, как тебе сейчас." : p.guide);
            image.invalidate();
            if (!manual) a.later(Math.max(1L, (second + 1L) * 1000L - elapsed()), () -> tick(token, false));
        }

        void freeze() {
            if (done || paused) return;
            position = elapsed();
            paused = true;
            generation++;
            image.setKeepScreenOn(false);
            image.invalidate();
            pause.setText("Продолжить");
            next.setEnabled(false);
            status.setText("Пауза");
            if (breathing) { heading.setText("Пауза"); caption.setText("Дыши как удобно, без задержки."); }
            if (relaxing) caption.setText("Расслабь мышцы. Пока идёт пауза, не удерживай напряжение.");
        }

        void toggle() {
            if (paused) {
                paused = false;
                pause.setText("Приостановить");
                next.setEnabled(true);
                image.setKeepScreenOn(!manual);
                if (breathing) { if (current().pose == 1) index++; beginStep(); return; }
                if (relaxing && index % 2 == 0) {
                    index++;
                    beginStep();
                    return;
                }
                caption.setText(current().guide);
                startMs = SystemClock.elapsedRealtime() - position;
                lastSecond = -1;
                tick(++generation, true);
            } else {
                freeze();
                a.say(relaxing ? "Отпусти напряжение." : "");
            }
        }

        void advance() {
            if (done || paused) return;
            if (breathing && current().pose != 1) {
                end();
                return;
            }
            index += relaxing && index % 2 == 0 ? 2 : 1;
            if (index >= steps.size()) end();
            else beginStep();
        }

        void end() {
            if (done) return;
            done = true;
            generation++;
            image.setKeepScreenOn(false);
            if (id.equals("joy")) reflect(steps.get(0).guide);
            else if (breathing) a.showFeedback("Теперь можно дышать как обычно. Спасибо, что даёшь себе эту паузу.",
                    "Как тебе после дыхания?",false);
            else if (id.equals("move")) a.showFeedback(a.praise.care(),"Помогло ли тебе движение?");
            else if (relaxing) a.showFeedback(a.praise.care(),"Как тебе после расслабления мышц?");
            else a.finishExercise();
        }
    }

    /** Art in 320 × 210 units. The text always carries the complete instruction. */
    private final class Illustration extends View {
        static final int INK = 0xff36583f, LEAF = 0xff668255, PALE = 0xffe6eedb;
        static final int GOLD = 0xffda9457, CLAY = 0xffad5c39, MILK = 0xfffffbef;
        private final Session session;
        private final Together friend=new Together(a,"care");
        private final String[] joys={"window","tea","music","write","walk","care"};
        private final String[] senses={"water","hug","tea","smell","listen","support","fabric"};
        private final int[] senseHeroes={0,1,3,2,1,0,3};
        private final int[] joyHeroes={2,3,1,0,2,1};
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rect = new RectF();

        Illustration(Session session) {
            super(a);
            this.session = session;
            setKeepScreenOn(!session.manual);
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setFakeBoldText(true);
        }

        private void oval(float x, float y, float rx, float ry, int c) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(c);
            canvas.drawOval(x-rx, y-ry, x+rx, y+ry, paint);
        }

        private void dot(float x, float y, float r, int c) { oval(x,y,r,r,c); }

        private Canvas canvas;

        @Override protected void onDraw(Canvas c) {
            super.onDraw(c);
            if (session.done) return;
            canvas = c;
            float scale = Math.min(getWidth() / 320f, getHeight() / 210f);
            c.save();
            c.translate(getWidth() / 2f, getHeight() / 2f);
            c.scale(scale,scale);
            c.translate(-160,-105);
            Step step = session.current();
            float t = session.elapsed() / 1000f;
            float part = session.manual ? 0 : Math.min(1f, t / step.seconds);
            boolean animate = ValueAnimator.areAnimatorsEnabled() && !session.paused;
            boolean shared=!session.breathing && !session.relaxing && a.companions.current()!=null;
            boolean sharedScene=shared && (session.manual || session.id.equals("joy"));
            boolean motion=ValueAnimator.areAnimatorsEnabled() && a.companions.moving();
            float phase=motion?t*(float)(Math.PI/3):0;
            if(session.id.equals("move")){
                float moment=animate || session.paused?t:1.35f;
                switch(step.pose){
                    case 0 -> Squat.draw(c,moment);
                    case 1 -> Squat.jump(c,moment);
                    case 2 -> Squat.walk(c,moment);
                    case 3 -> Squat.run(c,moment);
                    case 4 -> Squat.stretch(c,moment);
                }
                c.restore();canvas=null;
                if(animate)postInvalidateDelayed(33);
                return;
            }
            if(sharedScene){
                String activity=session.manual?senses[step.pose]:joys[step.pose];
                int hero=session.manual?senseHeroes[step.pose]:joyHeroes[step.pose];
                friend.drawScene(c,hero,activity,phase,false);
                c.restore();
                canvas=null;
                if(animate && motion)postInvalidateDelayed(50);
                return;
            }
            if (session.breathing) {
                float expansion = step.pose == 0 ? part : step.pose == 2 ? 1f-part : 1f;
                flower(animate || session.paused ? expansion : .7f, false);
                paint.setColor(INK);
                paint.setTextSize(27f);
                c.drawText(Integer.toString(Math.min(step.seconds, (int) t + 1)), 160, 114, paint);
            } else if (session.relaxing) {
                Muscle.draw(c,a,step.pose,session.index % 2 == 0 && !session.paused,animate && motion?t:2f);
            } else {
                flower(.85f, true);
            }
            if (!session.manual) {
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(3.5f);
                rect.set(60,5,260,205);
                paint.setColor(0x35668255);
                c.drawOval(rect, paint);
                paint.setColor(LEAF);
                c.drawArc(rect,-90,part*360,false,paint);
            }
            c.restore();
            canvas = null;
            if (animate && !session.manual && !session.id.equals("joy")) postInvalidateOnAnimation();
        }

        private void flower(float amount, boolean sun) {
            float radius = 30 + 54 * (.5f - .5f * (float) Math.cos(Math.PI * amount));
            dot(160,105,radius+8,PALE);
            for (int i = 0; i < 10; i++) {
                canvas.save();
                canvas.rotate(i * 36,160,105);
                oval(160,105-radius*.55f, radius*.24f, radius*.45f,
                     i%2 == 0 ? 0x997ca067 : 0x99a6c38c);
                canvas.restore();
            }
            dot(160,105,sun ? 30 : 21,MILK);
            if (sun) dot(160,105,19,GOLD);
        }
    }
}
