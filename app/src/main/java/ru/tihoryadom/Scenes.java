package ru.tihoryadom;

import android.animation.ValueAnimator;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

/** Four self-contained illustrations. Positions and tap regions share a 360 × 320 artboard. */
final class Scenes {
    private static final String[] TITLES = {
        "Цветы под звёздами", "Тихая комната", "Щенок рядом", "Сад на окне"
    };
    private static final String[] INTRO = {
        "На лугу в духе Ван Гога спрятались 5 красных, 4 синих, 3 зелёных, 2 жёлтых и 1 белый цветок. Касайся их в любом порядке.",
        "Здесь спрятались кошка, ручка и чашка. Если хочется, найди их и коснись каждой находки.",
        "Проведи пальцем по шёрстке щенка или просто коснись его. Можно выбрать и другое занятие.",
        "Коснись горшка и выбери, как позаботиться о растении. После трёх разных действий оно зацветёт."
    };
    private static final int[] PETALS = {
        0xffef5446, 0xff3887fa, 0xff67cc63, 0xffffce46, 0xfffffff8
    };
    private static final String[] COLORS = {"Красный", "Синий", "Зелёный", "Жёлтый", "Белый"};
    private static final int[] FIELD = {1,0,2,1,0, 3,2,0,4,1, 0,1,3,2,0};
    private static final String[] ITEMS = {"Кошка", "Ручка", "Чашка"};
    private static final String[] FOUND = {
        "Кошка дремлет на мягкой подушке.", "Ручка лежит на краю раскрытой тетради.",
        "Нашлась чашка. Видишь, как над ней вьётся пар?"
    };
    private static final String[] DOG_ACTIONS = {
        "Погладить", "Покормить", "Дать воды", "Поиграть с мячом", "Уложить спать", "Расчесать"
    };
    private static final String[] DOG_REPLY = {
        "Щенок прикрыл глаза и подставил мягкую щёку.",
        "Щенок хрустит кормом и виляет хвостом.",
        "Щенок пьёт воду маленькими глотками.",
        "Мяч подпрыгнул. Щенок ловит его взглядом!",
        "Щенок уютно устроился и задремал. Можно немного побыть с ним в тишине.",
        "Щётка мягко скользит по шёрстке. Щенок довольно щурится."
    };
    private static final String[] PLANTS = {"Ромашка", "Астра", "Календула"};
    private static final String[] CARE = {"Полить", "Удобрить", "Протереть листья"};
    private static final String[] CARE_DONE = {"Земля увлажнена.", "Корни получили питание.", "Листья блестят."};
    private static final String GARDEN_KEY = "garden.v1";
    private static final int INK = 0xff413629, CREAM = 0xfffff2ce;

    private final MainActivity a;
    private Picture picture;
    private TextView message;
    private final Button[] tools = new Button[3];
    private Button replant;
    private int kind, picked, selected, garden, action, last;
    private float phase = 1;
    private ValueAnimator motion;

    Scenes(MainActivity activity) {
        a = activity;
    }

    void open(String id) {
        kind = switch (id) {
            case "flowers" -> 0;
            case "find" -> 1;
            case "dog" -> 2;
            case "garden" -> 3;
            default -> throw new IllegalArgumentException(id);
        };
        a.page(TITLES[kind], a::choose);
        picked = selected = 0;
        action = last = -1;
        phase = 1;
        a.text(INTRO[kind]);
        picture = new Picture();
        a.add(picture, 310);
        message = a.card("");
        message.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        switch (kind) {
            case 0 -> {
                for (int i = 0; i < FIELD.length; i++) {
                    picture.target(x(i), y(i), 66, 64, COLORS[FIELD[i]] + " цветок");
                }
                message.setText("Можно начать с любого цветка, который тебе понравился.");
            }
            case 1 -> {
                picture.target(84, 180, 138, 108, ITEMS[0]);
                picture.target(186, 276, 119, 68, ITEMS[1]);
                picture.target(290, 223, 108, 91, ITEMS[2]);
                message.setText("Посмотри, куда падает свет из окна.");
            }
            case 2 -> {
                picture.target(177, 154, 227, 247, "Погладить щенка");
                message.setText("Щенок рядом. Можно просто посидеть вместе.");
                for (int i = 1; i < DOG_ACTIONS.length; i++) {
                    final int choice = i;
                    a.soft(DOG_ACTIONS[i], () -> play(choice));
                }
            }
            case 3 -> {
                try {
                    garden = Integer.parseInt(a.read(GARDEN_KEY)) & 511;
                } catch (NumberFormatException ignored) {
                    garden = 0;
                }
                for (int i = 0; i < PLANTS.length; i++) {
                    picture.target(68 + 112 * i, 165, 110, 228, PLANTS[i]);
                    final int choice = i;
                    tools[i] = a.soft(CARE[i], () -> tend(choice));
                }
                replant = a.soft("Посадить новые цветы", () -> {
                    garden = 0;
                    selected = 0;
                    action = -1;
                    a.save(GARDEN_KEY, "0");
                    refreshGarden();
                    picture.invalidate();
                    answer("Новый сад. Выбери первый цветок.");
                });
                while (selected < 2 && care(selected) == 7) selected++;
                refreshGarden();
                message.setText(plantStatus());
            }
        }
        a.button("Завершить упражнение", a::finishExercise);
        a.onLeave(this::stopMotion);
        a.say(INTRO[kind]);
    }

    private void answer(String text) {
        message.setText(text);
        a.say(text);
    }

    private static int x(int i) {
        return 36 + 72 * (i % 5) + (i / 5 == 1 ? 3 : -2);
    }

    private static int y(int i) {
        return 139 + 69 * (i / 5) + (i % 2 == 0 ? 2 : -3);
    }

    private boolean marked(int i) {
        return (picked & (1 << i)) != 0;
    }

    private void tap(int i) {
        if (kind == 2) {
            play(0);
        } else if (kind == 3) {
            selected = i;
            action = -1;
            refreshGarden();
            animate(420);
            answer(plantStatus());
        } else if (!marked(i)) {
            picked |= 1 << i;
            picture.getChildAt(i).setSelected(true);
            last = i;
            animate(530);
            String reply;
            if (kind == 0) {
                int[] remaining = new int[5];
                for (int j = 0; j < FIELD.length; j++) {
                    if (!marked(j)) remaining[FIELD[j]]++;
                }
                StringBuilder status = new StringBuilder(COLORS[FIELD[i]] + " цветок найден.");
                if (Integer.bitCount(picked) == FIELD.length) {
                    status.append(" Весь луг в огоньках. Можно просто полюбоваться им.");
                } else {
                    status.append("\nЕщё на лугу");
                    for (int j = 0; j < remaining.length; j++) {
                        if (remaining[j] > 0) {
                            status.append("  ").append(COLORS[j].toLowerCase(java.util.Locale.ROOT))
                                .append(" × ").append(remaining[j]);
                        }
                    }
                }
                reply = status.toString();
            } else {
                reply = FOUND[i];
                if (picked == 7) reply += " Все три находки здесь.";
                else {
                    reply += "\nЧто ещё есть в комнате?";
                    for (int j = 0; j < ITEMS.length; j++) {
                        if (!marked(j)) reply += "  " + ITEMS[j];
                    }
                }
            }
            answer(reply);
        }
    }

    private void play(int choice) {
        action = choice;
        animate(choice == 4 ? 2400 : 1850);
        answer(DOG_REPLY[choice]);
    }

    private int care(int i) {
        return (garden >> (3 * i)) & 7;
    }

    private String plantStatus() {
        if (garden == 511) return "Все три растения цветут. Сад останется таким до следующей встречи.";
        if (care(selected) == 7) return PLANTS[selected] + " уже цветёт. Можно выбрать другой горшок.";
        return PLANTS[selected] + ". Забота  " + Integer.bitCount(care(selected)) + " из 3.";
    }

    private void refreshGarden() {
        replant.setVisibility(garden == 511 ? View.VISIBLE : View.GONE);
        for (int j = 0; j < 3; j++) {
            boolean done = (care(selected) & (1 << j)) != 0;
            tools[j].setText(done ? CARE[j] + "  ✓" : CARE[j]);
            tools[j].setEnabled(!done);
            View pot = picture.getChildAt(j);
            pot.setSelected(selected == j);
            pot.setContentDescription(PLANTS[j] + (care(j) == 7
                ? ", цветёт" : ", выполнено действий " + Integer.bitCount(care(j)) + " из 3"));
        }
    }

    private void tend(int choice) {
        if ((care(selected) & (1 << choice)) != 0) return;
        action = choice;
        garden |= 1 << (3 * selected + choice);
        a.save(GARDEN_KEY, Integer.toString(garden));
        refreshGarden();
        animate(1550);
        answer(CARE_DONE[choice] + " " + plantStatus());
    }

    private void stopMotion() {
        if (motion != null) {
            motion.cancel();
            motion.removeAllUpdateListeners();
            motion = null;
        }
        phase = 1;
        if (picture != null) picture.invalidate();
    }

    private void animate(long duration) {
        stopMotion();
        if (!ValueAnimator.areAnimatorsEnabled()) return;
        motion = ValueAnimator.ofFloat(0f, 1f);
        motion.setDuration(duration);
        motion.addUpdateListener(v -> {
            phase = (float) v.getAnimatedValue();
            picture.invalidate();
        });
        motion.start();
    }

    // Real focusable targets allow TalkBack and keyboard input without requiring a gesture.
    private final class Picture extends ViewGroup {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private final RectF rect = new RectF();
        private float scale, dx, dy;
        private boolean stroking;
        private float fingerX, fingerY;

        Picture() {
            super(a);
            setWillNotDraw(false);
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeJoin(Paint.Join.ROUND);
        }

        final class Spot extends View {
            final int x, y, w, h;

            Spot(int index, int x, int y, int w, int h, String name) {
                super(a);
                this.x = x;
                this.y = y;
                this.w = w;
                this.h = h;
                setContentDescription(name);
                setFocusable(true);
                setOnClickListener(v -> tap(index));
                setOnFocusChangeListener((v, focused) -> Picture.this.invalidate());
            }

            @Override public CharSequence getAccessibilityClassName() {
                return Button.class.getName();
            }

            @Override public boolean onTouchEvent(MotionEvent e) {
                if (kind != 2) return super.onTouchEvent(e);
                int type = e.getActionMasked();
                if (type == MotionEvent.ACTION_DOWN || type == MotionEvent.ACTION_MOVE) {
                    if (type == MotionEvent.ACTION_DOWN) {
                        getParent().requestDisallowInterceptTouchEvent(true);
                        stopMotion();
                        action = 0;
                    }
                    stroking = true;
                    fingerX = (getLeft() + e.getX() - dx) / scale;
                    fingerY = (getTop() + e.getY() - dy) / scale;
                    Picture.this.invalidate();
                } else if (type == MotionEvent.ACTION_CANCEL || type == MotionEvent.ACTION_UP) {
                    stroking = false;
                    getParent().requestDisallowInterceptTouchEvent(false);
                    Picture.this.invalidate();
                    if (type == MotionEvent.ACTION_UP) performClick();
                }
                return true;
            }

            @Override public boolean performClick() {
                return super.performClick();
            }
        }

        void target(int x, int y, int w, int h, String name) {
            addView(new Spot(getChildCount(), x, y, w, h, name), new LayoutParams(1, 1));
        }

        @Override protected void onMeasure(int ws, int hs) {
            int width = MeasureSpec.getSize(ws);
            int height = resolveSize(Math.round(width * 320f / 360), hs);
            setMeasuredDimension(width, height);
            scale = Math.min(width / 360f, height / 320f);
            dx = (width - 360 * scale) / 2;
            dy = (height - 320 * scale) / 2;
            for (int i = 0; i < getChildCount(); i++) {
                Spot s = (Spot) getChildAt(i);
                s.measure(MeasureSpec.makeMeasureSpec(Math.round(s.w * scale), MeasureSpec.EXACTLY),
                        MeasureSpec.makeMeasureSpec(Math.round(s.h * scale), MeasureSpec.EXACTLY));
            }
        }

        @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
            for (int i = 0; i < getChildCount(); i++) {
                Spot s = (Spot) getChildAt(i);
                int left = Math.round(dx + s.x * scale) - s.getMeasuredWidth() / 2;
                int top = Math.round(dy + s.y * scale) - s.getMeasuredHeight() / 2;
                s.layout(left, top, left + s.getMeasuredWidth(), top + s.getMeasuredHeight());
            }
        }

        @Override protected void onDraw(Canvas c) {
            c.save();
            c.translate(dx, dy);
            c.scale(scale, scale);
            rect.set(0, 0, 360, 320);
            path.rewind();
            path.addRoundRect(rect, 24, 24, Path.Direction.CW);
            c.clipPath(path);
            switch (kind) {
                case 0 -> meadow(c);
                case 1 -> room(c);
                case 2 -> puppy(c);
                case 3 -> windowsill(c);
            }
            for (int i = 0; i < getChildCount(); i++) {
                Spot s = (Spot) getChildAt(i);
                if (kind < 2 && marked(i)) {
                    float cx = s.x + s.w * .22f;
                    float cy = s.y - s.h * .24f;
                    if (last == i && phase < 1) {
                        ring(c, cx, cy, 10 + 20 * phase, 2, Color.argb((int)(220*(1-phase)),255,253,218));
                    }
                    dot(c, cx, cy, 11, 0xfffffde8);
                    dot(c, cx, cy, 9.5f, 0xff346449);
                    line(c, cx-4, cy, cx-1, cy+3, 2, Color.WHITE);
                    line(c, cx-1, cy+3, cx+5, cy-4, 2, Color.WHITE);
                }
                if (s.isFocused()) {
                    p.setStyle(Paint.Style.STROKE);
                    rect.set(s.x - s.w/2f, s.y - s.h/2f, s.x + s.w/2f, s.y + s.h/2f);
                    p.setStrokeWidth(5); p.setColor(0xff174f3b);
                    c.drawRoundRect(rect, 13, 13, p);
                    p.setStrokeWidth(2); p.setColor(Color.WHITE);
                    c.drawRoundRect(rect, 13, 13, p);
                }
            }
            c.restore();
        }

        private void sky(Canvas c, int upper, int lower) {
            p.setShader(new LinearGradient(0, 0, 0, 290, upper, lower, Shader.TileMode.CLAMP));
            box(c, 0, 0, 360, 320, 0, Color.WHITE);
            p.setShader(null);
        }

        private void box(Canvas c, float l, float t, float r, float b, float rad, int color) {
            p.setStyle(Paint.Style.FILL);
            p.setColor(color);
            c.drawRoundRect(l,t,r,b,rad,rad,p);
        }

        private void oval(Canvas c, float x, float y, float rx, float ry, float angle, int color) {
            c.save();
            c.rotate(angle, x, y);
            p.setStyle(Paint.Style.FILL);
            p.setColor(color);
            c.drawOval(x-rx, y-ry, x+rx, y+ry, p);
            c.restore();
        }

        private void dot(Canvas c, float x, float y, float radius, int color) {
            p.setStyle(Paint.Style.FILL); p.setColor(color);
            c.drawCircle(x,y,radius,p);
        }

        private void stroke(float width, int color) {
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(width); p.setColor(color);
        }

        private void ring(Canvas c, float x, float y, float radius, float width, int color) {
            stroke(width,color);
            c.drawCircle(x,y,radius,p);
        }

        private void line(Canvas c, float x, float y, float xx, float yy, float width, int color) {
            stroke(width,color);
            c.drawLine(x,y,xx,yy,p);
        }

        private void curve(Canvas c, float x, float y, float u, float v, float xx, float yy, float width, int color) {
            path.rewind(); path.moveTo(x,y); path.quadTo(u,v,xx,yy);
            stroke(width,color);
            c.drawPath(path,p);
        }

        private void triangle(Canvas c, float x, float y, float u, float v, float xx, float yy, int color) {
            path.rewind(); path.moveTo(x,y); path.lineTo(u,v); path.lineTo(xx,yy); path.close();
            p.setStyle(Paint.Style.FILL); p.setColor(color);
            c.drawPath(path,p);
        }

        private void sparkle(Canvas c, float x, float y, float size, int color) {
            oval(c,x,y,size,size*.16f,0,color);
            oval(c,x,y,size*.18f,size*1.25f,0,color);
        }

        private float wave(float radians) {
            return (float) Math.sin(radians);
        }

        private void flower(Canvas c, float x, float y, float size, int color, int petals) {
            c.save();
            c.translate(x,y);
            c.scale(size,size);
            for (int k = 0; k < petals; k++) {
                c.rotate(360f/petals);
                float stem = k%2 == 0 ? 14 : 12;
                oval(c,0,-stem,8,13,6,0x55203226);
                oval(c,0,-stem,7.1f,12,6,color);
                oval(c,-3,-stem-2,1.7f,6,11,0x66ffffff);
                line(c,0,-7,2,-16,1.4f,0x41322923);
            }
            dot(c,0,0,9,0xff783d26);
            dot(c,0,0,7,0xffb76927);
            for (int i=0; i<7; i++) {
                c.rotate(360f/7);
                dot(c,0,4.6f,1.6f,0xffffda7c);
            }
            dot(c,0,0,2,CREAM);
            c.restore();
        }

        private void meadow(Canvas c) {
            sky(c,0xff233863,0xff569ba7);
            // Short directional marks follow the currents in the night sky.
            for (int row = 0; row < 17; row++) {
                for (int j = 0; j < 31; j++) {
                    float x = 12*j + row%3*3;
                    float a = x*.031f + row*.24f;
                    float y = row*6 + 8*wave(a);
                    line(c,x,y,x+8,y+2*wave(a+1.57f),2.6f,
                            (row+j)%4==0 ? 0x6051bce7 : 0x3865a3d8);
                }
            }
            for (int i=0; i<105; i++) {
                float t = .16f*i;
                float r = 2 + t*2.15f;
                float x = 148+r*1.65f*wave(t+1.57f), y = 44+r*.85f*wave(t);
                float u = t+.12f;
                line(c,x,y,148+r*1.65f*wave(u+1.57f),44+r*.85f*wave(u),
                        3+i*.018f,i%3==0 ? 0xffa4d5d4 : 0xff77b4cb);
            }
            for (int i=0; i<8; i++) {
                int x = 18+(i*79)%325, y = 14+(i*37)%57;
                if ((x>93 && x<203) || x>275) continue;
                dot(c,x,y,11,0x3cffe3a2);
                sparkle(c,x,y,6,0xffffeebb);
                dot(c,x,y,3,CREAM);
            }
            for (int r=32; r>16; r-=5) ring(c,302,42,r,3,0x54fbd978);
            dot(c,302,42,18,0xffffdd71);
            dot(c,309,36,14,0xff40688d);
            oval(c,255,140,186,68,-7,0xff284f66);
            oval(c,60,153,190,69,6,0xff243f54);
            for (int j=0; j<5; j++) {
                int x=138+j*28, y=92+j%3*4;
                box(c,x,y,x+22,y+23,1,0xff958665);
                triangle(c,x-3,y,x+10,y-11,x+25,y,0xff623e36);
                box(c,x+5,y+5,x+9,y+12,1,0xffffe697);
            }
            oval(c,180,254,305,150,-3,0xff244d47);
            for (int i=0; i<340; i++) {
                int x=i*139%371, y=116+i*97%214;
                line(c,x,y,x+5*wave(i),y-6-i%8,2,
                        i%3==0 ? 0x66739c56 : 0x58587f6c);
            }
            for (int i=0; i<FIELD.length; i++) {
                int x=x(i), y=y(i);
                curve(c,x,y,x-5,y+20,x+3,y+44,4,0xff80a36b);
                oval(c,x-10,y+29,11,4,29,0xff658c63);
                oval(c,x+8,y+26,10,4,-42,0xff86a867);
                flower(c,x,y,(i==last ? 1+.17f*wave(phase*3.14159f) : 1),PETALS[FIELD[i]],7+i%3);
            }
        }

        private void landscape(Canvas c) {
            sky(c,0xffafd7d2,0xffffefc9);
            dot(c,280,62,43,0x55ffe9ae);
            dot(c,280,62,30,0xffffe7ab);
            oval(c,101,47,45,7,0,0x99ffffef);
            oval(c,93,42,19,10,0,0x99ffffef);
            oval(c,28,186,192,80,5,0xff97bba2);
            oval(c,309,178,180,69,-4,0xff85a68b);
            oval(c,76,237,235,77,-6,0xff657f62);
            for (int i=0; i<10; i++) {
                int x=20+i*37, y=146+i*23%42;
                oval(c,x,y,10,27+i%3*3,0,i%2==1 ? 0xff54785d : 0xff608a71);
            }
            box(c,0,0,360,13,0,0xfff9e3be);
            box(c,0,0,14,260,0,0xfff9e3be);
            box(c,346,0,360,260,0,0xfff9e3be);
            box(c,0,88,360,96,0,0xffffebc9);
        }

        private void room(Canvas c) {
            landscape(c);
            box(c,155,0,166,200,0,0xfff6dfb4);
            box(c,0,169,360,320,0,0xffd5a477);
            box(c,0,167,360,177,1,0xffffdda1);
            for (int i=0; i<5; i++) {
                oval(c,17+i*13,36,14,112,14, i%2==0?0xffdda58a:0xffe6b495);
            }
            // Hanging plant and framed botanical print.
            box(c,236,0,360,168,0,0xffeccea4);
            box(c,266,25,338,115,3,0xff916446);
            box(c,270,29,334,111,1,CREAM);
            line(c,302,100,302,56,2,0xff557853);
            oval(c,292,82,12,5,28,0xff759160);
            oval(c,312,91,12,5,-36,0xff557853);
            flower(c,302,58,.65f,0xffed9660,8);
            line(c,116,0,92,59,2,INK);
            line(c,116,0,140,59,2,INK);
            for (int i=0; i<11; i++) {
                oval(c,116+23*wave(i*2),49+8*wave(i),7,18,8*i-40,
                        i%2==1 ? 0xff456849 : 0xff799657);
            }
            box(c,93,53,139,79,12,0xffbe704c);
            box(c,89,52,143,60,3,0xffe59b69);
            for (int i=0; i<6; i++) {
                oval(c,140+5*wave(i),57+i*6,7,4,i%2==0?35:-35,0xff608045);
            }
            // The cat on its cushion.
            oval(c,83,222,81,12,0,0x30925530);
            box(c,10,187,154,222,19,0xff748d83);
            line(c,20,208,144,208,2,0xffb3c39e);
            oval(c,69,179,52,30,-12,0xffd88043);
            for (int i=0; i<3; i++) {
                oval(c,43+i*14,164-i*3,4,10,-16,0xffa75831);
            }
            curve(c,31,175,5,216,93,196,14,0xffbe6939);
            triangle(c,80,166,82,128,105,149,0xffdc8041);
            triangle(c,109,149,137,129,134,173,0xffdc8041);
            triangle(c,86,151,86,136,97,148,0xfff8bd99);
            triangle(c,119,150,132,138,130,156,0xfff8bd99);
            oval(c,108,170,33,26,0,0xffec9752);
            oval(c,106,180,20,12,0,CREAM);
            for (int side : new int[]{-1,1}) {
                int x=108+side*13;
                curve(c,x-6,168,x,174,x+6,168,2.4f,INK);
                line(c,108+side*14,180,108+side*40,177,1.4f,INK);
                line(c,108+side*14,182,108+side*37,187,1.4f,INK);
                oval(c,108+side*17,195,11,6,0,CREAM);
            }
            triangle(c,103,176,112,176,108,181,INK);
            // Books, tabletop, open notebook and fountain pen.
            for (int j=0; j<3; j++) {
                int x=173+j*4, y=180-j*16;
                box(c,x,y,x+72,y+16,4,j%2==0?0xff59776e:0xffad634c);
                box(c,x+3,y+3,x+66,y+13,3,0xffffe3bd);
            }
            box(c,0,229,360,320,3,0xffbd8159);
            box(c,0,228,360,234,1,0xffedbb84);
            oval(c,172,286,105,34,-5,0x23653a28);
            c.save(); c.rotate(-6,172,273);
            box(c,72,237,259,311,5,0xff698381);
            box(c,76,237,255,306,4,0xffffedc6);
            line(c,161,238,161,305,2,0xffe9cfaa);
            for (int j=0; j<6; j++) {
                line(c,85,248+9*j,150,248+9*j,1,0xffd6c6a9);
                line(c,171,248+9*j,243,248+9*j,1,0xffd6c6a9);
            }
            c.restore();
            c.save(); c.rotate(-22,186,276);
            box(c,135,270,233,282,5,0xff224764);
            box(c,195,270,200,282,1,0xffe1ae46);
            line(c,204,273,228,273,2,0xffefa84e);
            line(c,143,273,189,273,1.6f,0xff699699);
            triangle(c,136,270,125,276,136,282,0xffda963a);
            c.restore();
            // Tea and steam.
            oval(c,291,248,53,10,0,0xfff2d2ac);
            ring(c,317,218,16,7,0xff34756d);
            box(c,253,196,315,247,16,0xff43867b);
            oval(c,284,198,31,8,0,CREAM);
            oval(c,284,199,26,5,0,0xff995d39);
            flower(c,284,224,.47f,CREAM,7);
            for (int i=0; i<2; i++) {
                int x=276+i*14;
                curve(c,x,183,x-9,173,x,164,3,0x9ffffbed);
                curve(c,x,164,x+8,155,x,147,3,0x9ffffbed);
            }
        }

        private void heart(Canvas c, float x, float y, float s) {
            c.save();
            c.translate(x,y);
            c.scale(s,s);
            int rose=0xffd66a61;
            triangle(c,-12,0,12,0,0,13,rose);
            dot(c,-5.5f,-2,7,rose);
            dot(c,5.5f,-2,7,rose);
            c.restore();
        }

        private void puppy(Canvas c) {
            sky(c,0xfff4dfb9,0xfffbeed9);
            box(c,0,200,360,320,0,0xffdcaf82);
            box(c,0,192,360,203,0,0xffbc8b66);
            for (int j=0; j<4; j++) line(c,0,222+j*31,360,222+j*31,1,0xffc8956f);
            for (int j=0; j<9; j++) {
                oval(c,32+19*wave(j*4),112+18*wave(j),9,26,j*14-60,
                        j%2==0?0xff698663:0xff91a373);
            }
            box(c,9,129,58,185,10,0xffab684e);
            box(c,5,128,62,140,3,0xffc47a57);
            oval(c,177,262,156,47,0,0xff799183);
            oval(c,177,261,148,41,0,0xffb1c19b);
            oval(c,177,261,140,35,0,0xff89a48c);
            oval(c,179,255,105,23,0,0x32663415);
            float happy = stroking ? 1 : wave(phase*3.14159f);
            float wag = action == 4 ? 0 : 17*happy*wave(phase*28);
            float sleep = action == 4 ? phase : 0;
            int caramel=0xffcd7941, light=0xffefb46f, milk=0xffffe8be;
            c.save();
            c.translate(0, sleep*54);
            c.scale(1,1-sleep*.21f);
            curve(c,223,231,275+wag,241,276+wag,177,25,caramel);
            curve(c,276+wag,185,275+wag,175,271+wag,169,25,milk);
            oval(c,175,207,69,59,0,light);
            oval(c,174,225,43,44,0,milk);
            for (int side : new int[]{-1,1}) {
                oval(c,175+side*54,242,24,22,0,caramel);
                oval(c,175+side*32,234,19,34,side*6,light);
                oval(c,175+side*32,257,22,13,0,milk);
                for (int k=-1; k<=1; k++) {
                    line(c,175+side*32+k*7,261,175+side*32+k*7,267,1.8f,0xffdcad7b);
                }
            }
            box(c,122,160,227,191,15,0xff446e68);
            dot(c,175,193,10,0xffde9c36);
            dot(c,175,192,7,0xffffd272);
            float nod = action==1 || action==2 ? happy*(13+5*wave(phase*26)) : sleep*30;
            c.save();
            c.translate(175,106+nod);
            c.rotate(stroking ? (fingerX-175)*.09f : (action==3 ? -9 : 8)*happy+sleep*10);
            for (int side : new int[]{-1,1}) {
                oval(c,side*71,0,29,53,-28*side+wag*.6f,0xff99532e);
                oval(c,side*79,6,17,37,-25*side+wag*.6f,0xffb86533);
            }
            oval(c,0,0,77,68,0,light);
            oval(c,32,-8,28,39,-4,caramel);
            oval(c,0,-13,15,54,0,milk);
            oval(c,0,31,45,30,0,milk);
            for (int side : new int[]{-1,1}) {
                int x=33*side;
                if (action==4 || stroking || ((action==0 || action==5) && happy>.24f)) {
                    curve(c,x-11,6,x,14,x+11,6,4,INK);
                } else {
                    float look = action==3 ? 3*wave(phase*9) : 0;
                    oval(c,x+look,4,8,10,0,INK);
                    dot(c,x-2+look,0,2.7f,Color.WHITE);
                }
                oval(c,x,-16,9,3,side*12,milk);
                oval(c,x*1.35f,22,12,5,side*7,0x80e98c74);
            }
            if (action!=4) box(c,-10,38,10,55+happy*5,9,0xffdb7974);
            curve(c,-19,32,-11,48,0,35,3,INK);
            curve(c,19,32,11,48,0,35,3,INK);
            oval(c,0,23,15,10,0,INK);
            oval(c,-4,20,5,2,0,0xff927d67);
            c.restore();
            c.restore();
            if (action==1 || action==2) {
                box(c,113,267,237,302,16,0xffb65946);
                oval(c,175,269,62,13,0,CREAM);
                oval(c,175,269,56,10,0,action==1?0xff945b39:0xff76baca);
                if (action==1) {
                    for (int j=0; j<21; j++) {
                        dot(c,130+j*29%92,261+j*7%12,5,j%2==0?0xff784025:0xffaa6031);
                    }
                } else curve(c,143,267,163,273,181,267,3,Color.WHITE);
                heart(c,175,291,.56f);
            }
            if (action==3) {
                float x=48+245*phase, y=269-Math.abs(wave(phase*9.42478f))*(88-50*phase);
                oval(c,x,290,24,5,0,0x4d70462b);
                c.save(); c.rotate(phase*540,x,y);
                dot(c,x,y,24,0xffd76548);
                curve(c,x-16,y-17,x+5,y,x-16,y+17,4,CREAM);
                curve(c,x+16,y-17,x-5,y,x+16,y+17,4,CREAM);
                c.restore();
            }
            if (action==4) {
                for (int j=0; j<3; j++) {
                    int x=263+j*23;
                    float y=122-j*21-phase*18;
                    line(c,x,y,x+11,y,3,0xff526d68);
                    line(c,x+11,y,x,y+12,3,0xff526d68);
                    line(c,x,y+12,x+11,y+12,3,0xff526d68);
                }
            } else if (action==5) {
                float x=267-74*happy, y=204-150*happy+13*wave(phase*21);
                c.save(); c.rotate(-23,x,y);
                box(c,x,y-6,x+61,y+6,6,0xff965d3c);
                box(c,x-26,y-11,x+20,y+16,7,0xfff4d18e);
                for (int j=0; j<7; j++) line(c,x-21+j*6,y+11,x-21+j*6,y+23,3,INK);
                c.restore();
            }
            if (stroking) heart(c,fingerX,fingerY-14,.9f);
            else if (action!=4 && action>=0) heart(c,281,73-32*happy,.93f+happy*.32f);
        }

        private void windowsill(Canvas c) {
            landscape(c);
            box(c,0,234,360,320,0,0xffddb07d);
            box(c,0,234,360,248,0,0xffffd6a0);
            for (int j=0; j<3; j++) {
                int x=68+j*112;
                int mask=care(j);
                if (selected==j) {
                    box(c,x-53,45,x+53,293,26,0x55fffadd);
                    oval(c,x,272,53,15,0,0xff3d6947);
                    oval(c,x,272,49,12,0,0xffe6eedb);
                } else oval(c,x,271,48,12,0,0x3576412b);
                float t=selected==j && action>=0 ? phase : 1;
                float growth=(mask==7 ? t : 0);
                float y=119-Integer.bitCount(mask)*6-10*growth;
                int stemColor=(mask&2)==2 ? 0xff346342 : 0xff4b774f;
                curve(c,x,217,x+10,y+30,x,y,4,stemColor);
                for (int k=0; k<4; k++) {
                    int sign=k%2==0?1:-1;
                    int u=x+sign*20+4, v=184-15*k;
                    oval(c,u,v,25,11,-32*sign,stemColor);
                    line(c,u-sign*17,v+10,u+sign*12,v-7,1.8f,0xff91b771);
                    if ((mask&4)!=0 && k%2==0) sparkle(c,u+9,v-8,5,CREAM);
                }
                if (mask==7) {
                    int color=j==0 ? Color.WHITE : j==1 ? 0xffee8aa1 : 0xffffb42d;
                    flower(c,x,y,.5f+growth*.91f,color,j==0?12:j==1?9:14);
                } else {
                    oval(c,x,y,11,17,0,0xff638948);
                    oval(c,x-5,y+5,7,13,-21,0xff96b56c);
                }
                int pot=j==0 ? 0xffbc644c : j==1 ? 0xff507b83 : 0xffc58330;
                box(c,x-36,213,x+36,273,15,pot);
                box(c,x-42,208,x+42,228,7,pot);
                oval(c,x,208,42,10,0,pot);
                oval(c,x,208,36,6,0,(mask&1)==1?0xff533629:0xff916145);
                line(c,x-33,229,x+33,229,2,0x56623922);
                for (int k=0; k<3; k++) {
                    ring(c,x-17+k*17,248,5,1.6f,CREAM);
                    if ((mask&(1<<k))!=0) dot(c,x-17+k*17,248,3.8f,CREAM);
                }
                if (j==selected) {
                    triangle(c,x-9,307,x,295,x+9,307,0xff32593d);
                    if (action>=0 && t<1) {
                        if (action==2) {
                            float u=x+22*wave(t*10), v=130+t*56;
                            box(c,u-18,v-10,u+18,v+10,6,0xffffe894);
                            sparkle(c,u+21,v-11,7,Color.WHITE);
                        } else {
                            for (int k=0; k<8; k++) {
                                float drop=Math.max(0, Math.min(1,(t-k*.052f)*1.6f));
                                if (drop==0 || drop==1) continue;
                                int u=x-28+k*11%56;
                                float v=84+drop*124;
                                if (action==0) oval(c,u,v,4,7,0,0xff418ec8);
                                else dot(c,u,v,4.5f,0xff916029);
                            }
                        }
                    }
                }
            }
        }
    }
}
