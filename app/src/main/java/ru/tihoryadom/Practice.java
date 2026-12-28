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
        "Приседание", "Отжимание", "Шаг на месте", "Лёгкий бег", "Потягивание"
    };
    private static final String[] MOVE_GUIDES = {
        "Поставь стопы удобно. Слегка отведи таз назад, будто садишься на стул. Медленно выпрямись.",
        "Выбери опору на стену или пол. Сохраняя тело прямым, мягко согни руки и оттолкнись.",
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
        "Заметь знакомый приятный запах рядом. Дыши как обычно. Как бы ты описал этот запах?",
        "Найди один близкий звук, затем один далёкий. К какому хочется прислушаться?",
        "Почувствуй стопы на полу или спину на опоре. Заметь точки соприкосновения.",
        "Коснись рукава или края стола. Поверхность гладкая или шершавая, тёплая или прохладная?"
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
                a.practicePage("Дыхание", a::choose, "rest");
                a.heading("В своём ритме");
                a.text("Вдох на четыре счёта, задержка на два и выдох на четыре. Следи за цветком и слушай счёт.");
                a.card("Дыши без усилия. Если задержка некомфортна, сразу выдыхай. При головокружении остановись и дыши как обычно.");
                a.button("Начать 4–2–4 · 1 мин", () -> breathe(true));
                a.soft("Без задержки · 48 с", () -> breathe(false));
                break;
            case "move":
                a.practicePage("Движение", a::choose, "walk");
                a.text("Выбери одно движение или короткую серию. Убедись, что рядом достаточно места. Двигайся в своём темпе. При боли, одышке или головокружении остановись.");
                a.button("Все пять движений · 2 мин 30 с", () -> move(-1));
                for (int i = 0; i < MOVES.length; i++) {
                    int choice = i;
                    a.soft(MOVES[i] + " · 30 с", () -> move(choice));
                }
                break;
            case "body":
                a.practicePage("Расслабление тела", a::choose, "rest");
                a.heading("Практика по Джекобсону");
                a.text("Сядь или ляг с опорой. На несколько секунд чуть напряги подсвеченную зону, затем отпусти. Заметь разницу. Дыши свободно.");
                a.card("Болезненные места пропускай. Можно просто направлять внимание по телу без напряжения.");
                a.button("Коротко · 1 мин", () -> body(1));
                a.soft("Спокойно · 3 мин", () -> body(3));
                a.soft("Два круга · 7 мин", () -> body(7));
                break;
            case "senses":
                a.practicePage("Здесь и сейчас", a::choose, "hug");
                a.text("Обрати внимание на одно ощущение за раз. Можно выбрать любой шаг, пропустить остальные или закончить в любой момент.");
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
        a.practicePage("Маленькие шаги", a::choose, "tea");
        a.text("Что сейчас по силам? Достаточно одного маленького действия. Можно закончить раньше.");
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
            a.add(image, id.equals("joy") || manual ? shared ? 206 : 126 : 200);
            heading = a.heading("");
            heading.setGravity(Gravity.CENTER);
            caption = a.text("");
            caption.setGravity(Gravity.CENTER);
            pause = a.button("Приостановить", this::toggle);
            next = a.soft("", this::advance);
            a.soft("Выйти из практики", a::choose);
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
            done = true;
            generation++;
            image.setKeepScreenOn(false);
            if (id.equals("joy")) reflect(steps.get(0).guide);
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
        private final String[] senses={"water","hug","tea","smell","music","rest","fabric"};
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

        private void line(float x, float y, float ex, float ey, float width, int c) {
            paint.setColor(c);
            paint.setStrokeWidth(width);
            canvas.drawLine(x, y, ex, ey, paint);
        }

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
            boolean shared=a.companions.current()!=null;
            boolean sharedScene=shared && (session.manual || session.id.equals("joy"));
            boolean motion=ValueAnimator.areAnimatorsEnabled() && a.companions.moving();
            float phase=motion?t*(float)(Math.PI/3):0;
            if(sharedScene){
                String activity=session.manual?senses[step.pose]:joys[step.pose];
                friend.frame(c,activity,phase,false);
                c.restore();
                canvas=null;
                if(animate && motion)postInvalidateDelayed(50);
                return;
            }
            if(shared){
                float lift=0, tilt=0;
                if(motion && session.breathing){
                    float amount=step.pose==0?part:step.pose==2?1-part:1;
                    lift=amount*14;
                }else if(motion && session.relaxing){
                    lift=session.index%2==0?7:0;
                }else if(motion && session.id.equals("move")){
                    tilt=5f*(float)Math.sin(t*4);
                    lift=9f*Math.abs((float)Math.sin(t*3));
                }
                c.save();c.translate(49,169-lift);c.rotate(tilt);c.translate(-47,-102);
                a.companions.current().draw(c,94,102,phase);
                c.restore();
                c.translate(45,0);
            }
            if (session.breathing) {
                float expansion = step.pose == 0 ? part : step.pose == 2 ? 1f-part : 1f;
                flower(animate || session.paused ? expansion : .7f, false);
                paint.setColor(INK);
                paint.setTextSize(27f);
                c.drawText(Integer.toString(Math.min(step.seconds, (int) t + 1)), 160, 114, paint);
            } else if (session.relaxing) {
                silhouette(step.pose, session.index % 2 == 0 && !session.paused);
            } else if (session.id.equals("move")) {
                movement(step.pose, animate || session.paused ? t : .75f);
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

        private void silhouette(int zone, boolean tense) {
            dot(160,105,94,PALE);
            int hot = tense ? CLAY : LEAF;
            int base = 0xff9cb697;
            int glow = tense ? 0x60efa65d : 0x63739757;
            line(160,51,160,103,42,base);
            line(160,34,160,55,14,base);
            dot(160,28,15,zone == 2 ? hot : base);
            if (zone == 2) dot(160,28,22,glow);
            for (int side = -1; side <= 1; side += 2) {
                int shoulder = 160+side*22, hand = 160+side*39, hip = 160+side*10;
                int foot = 160+side*17;
                line(shoulder,58,hand,112,13,base);
                line(160,54,shoulder,58,17,zone==1 ? hot : base);
                dot(hand,114,8,zone==0 ? hot : base);
                line(hip,111,foot,180,16,base);
                line(hip,111,160+side*13,143,18,zone==4 ? hot : base);
                line(foot,182,foot+side*8,185,10,zone==5 ? hot : base);
                if (zone==0) dot(hand,114,15,glow);
                if (zone==1) dot(shoulder,57,15,glow);
                if (zone==4) oval(160+side*12,127,15,23,glow);
                if (zone==5) dot(foot+side*4,183,12,glow);
            }
            if (zone==3) {
                dot(160,94,24,glow);
                oval(160,94,17,13,hot);
            }
        }

        // Two equal bone lengths. The bend side selects elbow or knee direction.
        private void joint(float x, float y, float endX, float endY, float length,
                           float bend, float width, int color) {
            float dx = endX-x, dy = endY-y;
            float d = (float) Math.hypot(dx,dy);
            float lift = bend*(float)Math.sqrt(Math.max(0, length*length-d*d*.25f))/Math.max(d,1);
            float mx = (x+endX)*.5f + dy*lift, my = (y+endY)*.5f - dx*lift;
            line(x,y,mx,my,width,color);
            line(mx,my,endX,endY,width,color);
        }

        private void torso(float hipX, float hipY, float sx, float sy) {
            float dx=sx-hipX, dy=sy-hipY;
            float n = 20f / (float) Math.hypot(dx,dy);
            line(hipX,hipY,sx,sy,23,LEAF);
            dot(sx+n*dx,sy+n*dy,13,GOLD);
        }

        private void movement(int pose, float seconds) {
            dot(160,105,93,PALE);
            oval(160,186,95,5,0x36668255);
            float wave = (float) Math.sin(seconds*1.6f);
            float depth = .5f - .5f * (float) Math.cos(seconds*1.6f);
            if (pose == 0) {
                float x=157-24*depth, y=107+32*depth;
                float sx=x+10+24*depth, sy=y-50+11*depth;
                joint(x,y,163,179,37,1,14,INK);
                line(163,180,179,180,10,INK);
                torso(x,y,sx,sy);
                line(sx,sy,sx+56,sy+6,10,CLAY);
            } else if (pose == 1) {
                float sy=124+32*depth;
                float sx=201+12*depth;
                float hipX=65+(sx-65)*.59f, hipY=175+(sy-175)*.59f;
                line(65,175,71,183,9,INK);
                line(65,175,hipX,hipY,14,INK);
                torso(hipX,hipY,sx,sy);
                joint(sx,sy,207,181,29,-1,11,CLAY);
                line(205,181,218,181,8,CLAY);
            } else if (pose == 4) {
                float sx = 160+22*wave, sy=63+5*wave*wave;
                for (int d=-1;d<=1;d+=2) {
                    line(160+d*8,114,160+d*26,180,14,INK);
                    float f=Math.max(0,-d*wave);
                    float angle=2.86f*f;
                    float x=sx+d*11, y=sy;
                    float ex=x+d*30*(float)Math.sin(angle), ey=y+30*(float)Math.cos(angle);
                    float endAngle=angle+f*.79f;
                    line(x,y,ex,ey,10,CLAY);
                    line(ex,ey,ex+d*28*(float)Math.sin(endAngle),
                         ey+28*(float)Math.cos(endAngle),10,CLAY);
                }
                torso(160,114,sx,sy);
            } else {
                boolean run = pose == 3;
                float swing=(float)Math.sin(seconds*(run ? 7f : 3.6f));
                float hipY=110 - (run ? 7 : 3)*swing*swing;
                float sx=run ? 171 : 162, sy=hipY-49;
                for (int d=-1;d<=1;d+=2) {
                    float lift=Math.max(0,d*swing);
                    float x=158+d*swing*(run ? 29 : 9);
                    float y=179-lift*(run ? 32 : 22)-(run ? 13 : 4)*swing*swing;
                    int color=d<0 ? 0xff839c7c : INK;
                    joint(155,hipY,x,y,35,1,13,color);
                    line(x,y,x+12,y+2,9,color);
                    if (d==1) torso(155,hipY,sx,sy);
                    float ex=sx+10-d*swing*28, ey=sy+(run ? 27 : 40) - d*swing*8;
                    joint(sx,sy,ex,ey,27,-1,10,d<0 ? 0xffcd9c73 : CLAY);
                }
            }
        }
    }
}
