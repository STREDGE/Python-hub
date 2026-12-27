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

/** The puppy and the conservatory. Positions and tap regions share a 360 × 320 artboard. */
final class Scenes {
    private static final String[] TITLES = {
        "Щенок рядом", "Зимний сад"
    };
    private static final String[] INTRO = {
        "Проведи пальцем по шёрстке щенка или просто коснись его. Можно выбрать и другое занятие.",
        "Коснись горшка и выбери, как позаботиться о растении. После трёх разных действий оно зацветёт."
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
    private static final String[] PLANTS = {"Роза", "Пион", "Ромашка"};
    private static final String[] CARE = {"Полить", "Удобрить", "Протереть листья"};
    private static final String[] CARE_DONE = {"Земля увлажнена.", "Корни получили питание.", "Листья блестят."};
    private static final String GARDEN_KEY = "garden.v1";
    private static final int INK = 0xff413629, CREAM = 0xfffff2ce;

    private final MainActivity a;
    private Picture picture;
    private TextView message;
    private final Button[] tools = new Button[3];
    private Button replant;
    private int kind, selected, garden, action;
    private float phase = 1;
    private ValueAnimator motion;

    Scenes(MainActivity activity) {
        a = activity;
    }

    void open(String id) {
        kind = switch (id) {
            case "dog" -> 2;
            case "garden" -> 3;
            default -> throw new IllegalArgumentException(id);
        };
        a.page(TITLES[kind-2], a::choose);
        selected = 0;
        action = -1;
        phase = 1;
        a.text(INTRO[kind-2]);
        picture = new Picture();
        a.add(picture, 310);
        message = a.card("");
        message.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        switch (kind) {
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
        a.say(INTRO[kind-2]);
    }

    private void answer(String text) {
        message.setText(text);
        a.say(text);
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
                case 2 -> puppy(c);
                case 3 -> windowsill(c);
            }
            for (int i = 0; i < getChildCount(); i++) {
                Spot s = (Spot) getChildAt(i);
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
            Conservatory.draw(c,garden,selected,action,phase);
        }
    }
}
