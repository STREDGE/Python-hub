package ru.tihoryadom;

import android.animation.ValueAnimator;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

/** The puppy and the conservatory. Positions and tap regions share a 360 × 320 artboard. */
final class Scenes {
    private static final String[] TITLES = {
        "Щенок рядом", "Зимний сад"
    };
    private static final String DOG_KEY = "dog.look.v1";
    private static final String[] GREETINGS = {
        "Рыжий щенок подставил щёку. Если хочется, погладь его пальцем.",
        "За окном дождик. Может, покатаем мяч по коврику?",
        "У щенка новый бантик. Можно мягко расчесать его шёрстку.",
        "За окном уже луна. Если хочешь, помоги щенку устроиться на ночь.",
        "Щенок вернулся с прогулки. Можно предложить ему немного воды."
    };
    // Back wall, glow, rug trim, rug, fur, markings, ears, bib and collar.
    private static final int[][] PALETTES = {
        {0xfff4dfb9,0xfffbeed9,0xff799183,0xff89a48c,0xffefb46f,0xffcd7941,0xff99532e,0xffffe8be,0xff446e68},
        {0xffa4c3b9,0xfff4efca,0xffbc8153,0xffdb9c69,0xffc68a62,0xff985b40,0xff62372c,0xffffdfb7,0xffb54c39},
        {0xffb6d4e5,0xfffff1cf,0xff54748a,0xff709caf,0xffffe4ae,0xffe6aa62,0xffb87239,0xfffff5df,0xff386577},
        {0xff52587d,0xffc89489,0xff754f68,0xff95647d,0xffbdb9ac,0xff858288,0xff514b52,0xfff9ebce,0xff745067},
        {0xfff5c2a8,0xfffbefd5,0xffa95e4e,0xffd98777,0xffdb9350,0xffb35d2c,0xff853c20,0xffffe0b0,0xff617b44}
    };
    private static final int[] TILT = {0,-10,8,-6,12};
    private static final String GARDEN_INTRO = "Выбери инструмент и цветок.";
    private static final String[] OBSERVATIONS = {
        "Посмотри, как свет ложится на белые лепестки.",
        "Заметь, как переливаются светло-розовые лепестки.",
        "Присмотрись к улыбке фиолетовой ромашки.",
        "Можно сравнить оттенки зелени на листьях.",
        "Какая из трёх ромашек сегодня притягивает взгляд?"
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
    private static final String[] PLANTS = {"Белая ромашка", "Розовая ромашка", "Фиолетовая ромашка"};
    private static final String[] TOOLS = {"Лейка", "Удобрение", "Салфетка"};
    private static final String[] NEEDS = {"Сухая\nземля", "Нужна\nподкормка", "Пыльные\nлистья"};
    private static final String[] HELP = {
        "Для сухой земли подойдёт лейка.",
        "Для подкормки пригодится удобрение.",
        "Пыль с листьев можно снять салфеткой."
    };
    private static final String[] PROMPTS = {
        "В каком горшке сухая земля?", "Какой ромашке нужна подкормка?",
        "На каких листьях собралась пыль?"
    };
    private static final String[][] REPLIES = {
        {"Земля под белой ромашкой стала влажной.", "Корни белой ромашки получили питание.",
            "На листьях белой ромашки снова играет свет."},
        {"Розовая ромашка напилась воды.", "Подкормка поможет розовой ромашке расти.",
            "Как блестят листья розовой ромашки!"},
        {"Вода дошла до корней фиолетовой ромашки.", "У фиолетовой ромашки есть силы для роста.",
            "Листья фиолетовой ромашки теперь чистые."}
    };
    private static final String GARDEN_KEY = "garden.v1";
    private static final String ROUND_KEY = "garden.order.v1";
    private static final String BLOOMING = "Все три ромашки цветут. Сад останется таким до следующей встречи.";
    private static final int INK = 0xff413629, CREAM = 0xfffff2ce;

    private final MainActivity a;
    private Picture picture;
    private TextView message;
    private final Button[] tools = new Button[3];
    private final TextView[] labels = new TextView[3];
    private final TextView[] needs = new TextView[3];
    private Button replant;
    private LinearLayout toolRow;
    private TextView instruction;
    private int round, armed, puppyTurns, look;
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
        if(kind==2)a.practicePage(TITLES[0],a::choose,"care");
        else a.page(TITLES[1],a::choose);
        selected = action = armed = -1;
        puppyTurns = 0;
        phase = 1;
        if (kind==2) look = advance(DOG_KEY,GREETINGS.length);
        instruction = Guide.note(a,null,kind==2 ? GREETINGS[look] : GARDEN_INTRO);
        picture = new Picture();
        a.add(picture, kind == 2 ? 310 : -2);
        if (kind == 2) {
            message = a.card(look==0 ? "Можно просто посидеть рядом." : "Щенка можно погладить пальцем или просто побыть рядом.");
            picture.target(177, 154, 227, 247, "Погладить щенка");
            for (int i = 1; i < DOG_ACTIONS.length; i++) {
                final int choice = i;
                a.soft(DOG_ACTIONS[i], () -> play(choice));
            }
        } else {
            openGarden();
        }
        message.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        Guide.rail(a,a.soft("Повтор",()->a.say(instruction.getText().toString())),
            a.soft("Пауза",()->a.say("")),a.button("Завершить упражнение",a::finishExercise));
        a.onLeave(this::stopMotion);
        a.say(kind==2 ? GREETINGS[look] : instruction.getText()+(garden==511 ? ". " : " ")+message.getText());
    }

    private void answer(String text) {
        message.setText(text);
        a.say(text);
    }

    private void tap(int i) {
        if (kind == 2) {
            play(0);
        } else if (kind == 3) {
            tend(i);
        }
    }

    private void play(int choice) {
        action = choice;
        animate(choice == 4 ? 2400 : 1850);
        String warmth = switch (++puppyTurns % 5) {
            case 2 -> " Как бережно у тебя получается!";
            case 4 -> " Столько тепла в этой заботе!";
            default -> "";
        };
        answer(DOG_REPLY[choice] + warmth);
    }

    private void openGarden() {
        garden = loadNumber(GARDEN_KEY,512,0);
        // Only a completely fresh bed rotates. Existing plants keep both mask and sequence.
        round = garden==0 ? advance(ROUND_KEY,6) : loadNumber(ROUND_KEY,6,0);
        LinearLayout captions = row(4);
        toolRow = row(7);
        for (int j=0; j<3; j++) {
            final int i = j;
            picture.target(68+112*i,162,112,248,PLANTS[i]);

            LinearLayout plant = new LinearLayout(a);
            plant.setOrientation(LinearLayout.VERTICAL);
            plant.setGravity(Gravity.CENTER);
            plant.setMinimumHeight(a.dp(62));
            plant.setPadding(a.dp(2),a.dp(4),a.dp(2),a.dp(5));
            plant.setOnClickListener(v -> tap(i));
            plant.setFocusable(true);
            captions.addView(plant,cell());
            TextView label = labels[i] = new TextView(a);
            label.setText(PLANTS[i]);
            label.setTextColor(0xff293c25);
            label.setTextSize(15);
            label.setMinLines(2);
            label.setBreakStrategy(android.text.Layout.BREAK_STRATEGY_BALANCED);
            label.setHyphenationFrequency(android.text.Layout.HYPHENATION_FREQUENCY_NONE);
            label.setTypeface(Typeface.SERIF,Typeface.BOLD);
            label.setGravity(Gravity.CENTER);
            label.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            label.setOnClickListener(v -> plant.performClick());
            label.setFocusable(false);
            plant.addView(label,-1,-2);
            TextView need = needs[i] = new TextView(a);
            need.setTextSize(13);
            need.setTextColor(0xff495435);
            need.setGravity(Gravity.CENTER);
            need.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            plant.addView(need,-1,-2);

            Button b = tools[i] = new Button(a);
            b.setText(TOOLS[i]);
            b.setAllCaps(false);
            b.setTextSize(15);
            b.setMinWidth(0);
            b.setMinimumWidth(0);
            b.setMinHeight(a.dp(62));
            b.setStateListAnimator(null);
            b.setCompoundDrawables(null,picture.icon(i),null,null);
            b.setCompoundDrawablePadding(a.dp(2));
            b.setPadding(a.dp(1),a.dp(4),a.dp(1),a.dp(5));
            b.setOnClickListener(v -> chooseTool(i));
            toolRow.addView(b,cell());
        }
        message = a.card(gardenGreeting());
        message.setTextSize(15);
        message.setPadding(a.dp(12),a.dp(9),a.dp(12),a.dp(9));
        replant = a.soft("Посадить новые цветы", this::newGarden);
        refreshGarden();
    }

    private LinearLayout row(int margin) {
        LinearLayout row = new LinearLayout(a);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setBaselineAligned(false);
        a.add(row,-2);
        ((LinearLayout.LayoutParams)row.getLayoutParams()).topMargin = a.dp(margin);
        return row;
    }

    private LinearLayout.LayoutParams cell() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,-1,1);
        lp.setMargins(a.dp(2),0,a.dp(2),0);
        return lp;
    }

    private int loadNumber(String key,int limit,int fallback) {
        try {
            int value = Integer.parseInt(a.read(key));
            return value>=0 && value<limit ? value : fallback;
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private int advance(String key,int count) {
        int value = (loadNumber(key,count,-1)+1)%count;
        a.save(key,Integer.toString(value));
        return value;
    }

    private String gardenGreeting() {
        if (garden==0) return "Подписи подскажут, что нужно белой, светло-розовой и фиолетовой ромашкам.";
        if (garden==511) {
            int note = advance("garden.bloom.v1",OBSERVATIONS.length);
            return OBSERVATIONS[note]+" Все цветы останутся здесь.";
        }
        // Rotate the suggestion, skipping finished plants. The player can choose any pot.
        int focus = loadNumber("garden.focus.v1",9,-1);
        do { focus = (focus+1)%9; } while (wanted(focus%3)<0);
        a.save("garden.focus.v1",Integer.toString(focus));
        int pot = focus%3, tool = wanted(pot);
        String note = switch (focus/3) {
            case 0 -> HELP[tool];
            case 1 -> "Если хочется, начни с этого цветка. "+HELP[tool];
            default -> "Можно присмотреться к этому горшку. "+HELP[tool];
        };
        return PLANTS[pot]+". "+note;
    }

    private void newGarden() {
        if (garden != 511) return;
        stopMotion();
        round = (round+1)%6;
        garden = 0;
        selected = action = armed = -1;
        a.save(ROUND_KEY,Integer.toString(round));
        a.save(GARDEN_KEY,"0");
        refreshGarden();
        answer("На окне три новые ромашки. Посмотри, что сейчас нужно каждой из них.");
    }

    private int care(int i) {
        return (garden >> (3*i)) & 7;
    }

    // Six rotations and directions. Skip any step already present in an older save.
    private int wanted(int i) {
        int step = round%2==0 ? 1 : 2;
        for (int k=0; k<3; k++) {
            int tool = (i+round+k*step)%3;
            if ((care(i) & (1<<tool)) == 0) return tool;
        }
        return -1;
    }

    private void refreshGarden() {
        boolean complete = garden==511;
        instruction.setText(complete ? "Сад в цвету" : GARDEN_INTRO);
        replant.setVisibility(complete ? View.VISIBLE : View.GONE);
        toolRow.setVisibility(complete ? View.GONE : View.VISIBLE);
        for (int j=0; j<3; j++) {
            int next = wanted(j);
            String need = next<0 ? "Цветёт" : NEEDS[next];
            String info = PLANTS[j]+". "+need.replace('\n',' ')+". Забота "+
                    Integer.bitCount(care(j))+" из 3.";
            needs[j].setText(need);
            View plant = (View)labels[j].getParent();
            plant.setContentDescription(info);
            plant.setBackground(new RippleDrawable(ColorStateList.valueOf(0x33748152),
                    a.shape(next<0 ? 0xffe6efd3 : 0xfafff9ec,14,
                            selected==j ? 0xff52633a : 0xffede5cc),null));
            View pot = picture.getChildAt(j);
            pot.setSelected(selected==j);
            pot.setContentDescription(info);
            boolean active = armed==j;
            tools[j].setSelected(active);
            tools[j].setTextColor(active ? Color.WHITE : 0xff354128);
            tools[j].setBackground(new RippleDrawable(ColorStateList.valueOf(0x44b4ca77),
                    a.shape(active ? 0xff45572e : 0xfff0efd9,16,
                            active ? 0xff304021 : 0xffc7c99e),null));
        }
        picture.invalidate();
    }

    private void chooseTool(int tool) {
        if (garden==511) return;
        stopMotion();
        selected = action = -1;
        armed = tool;
        refreshGarden();
        boolean useful = wanted(0)==tool || wanted(1)==tool || wanted(2)==tool;
        answer(TOOLS[tool]+". "+(useful ? PROMPTS[tool] :
                "Пока можно отложить. Подписи подскажут, что выбрать."));
    }

    private void tend(int i) {
        selected = i;
        action = -1;
        int need = wanted(i);
        if (need<0 || armed!=need) {
            refreshGarden();
            animate(420);
            if (garden==511) answer(BLOOMING);
            else if (need<0) answer(PLANTS[i]+" уже цветёт. Можно выбрать другой горшок.");
            else answer(PLANTS[i]+". "+HELP[need]+" Выбери инструмент и коснись ромашки.");
            return;
        }
        action = armed;
        armed = -1;
        garden |= 1 << (3*i+action);
        a.save(GARDEN_KEY,Integer.toString(garden));
        refreshGarden();
        animate(1550);
        String note = REPLIES[i][action];
        if (garden==511) note += " Все три ромашки цветут. Как здорово у тебя получается заботиться о саде!";
        else if (care(i)==7) note += " "+PLANTS[i]+" в цвету! Сколько тепла в твоей заботе.";
        answer(note);
        if(garden==511){
            replant.setVisibility(View.GONE);
            a.goalReached("Все три ромашки цветут! Как здорово у тебя получается заботиться о саде.",1650);
        }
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

        private void backdrop(Canvas c) {
            if (look==0) return;
            if (look==1 || look==3) {
                boolean night = look==3;
                box(c,267,20,344,133,30,0xff896549);
                box(c,271,24,340,129,28,0xfff8dab3);
                box(c,276,29,335,124,25,night ? 0xff293951 : 0xff829da5);
                if (night) {
                    dot(c,316,52,13,0xffffe796);
                    dot(c,321,48,11,0xff293951);
                    sparkle(c,295,58,4,CREAM);
                    sparkle(c,323,89,3,CREAM);
                    curve(c,0,9,83,60,172,0,1.8f,0xff554b4a);
                    for (int i=0;i<7;i++) {
                        float x=8+i*25, t=x/172;
                        float y=9*(1-t)*(1-t)+120*t*(1-t);
                        line(c,x,y,x,y+7,1.3f,INK);
                        dot(c,x,y+9,8,0x33ffeea6);
                        dot(c,x,y+9,3.8f,0xffffeda8);
                    }
                } else {
                    for (int row=0; row<5; row++) {
                        for (int k=0;k<4;k++) {
                            int x=289+k*12-row%2*4, y=42+row*16;
                            line(c,x,y,x-3,y+7,1.6f,0xc0e4fcfa);
                        }
                    }
                }
                line(c,305,28,305,125,4,CREAM);
                line(c,275,72,336,72,4,CREAM);
                box(c,260,125,351,136,4,CREAM);
            } else if (look==2) {
                dot(c,294,57,25,0xfff5bc65);
                oval(c,290,82,45,9,0,0xfffdf6e3);
                oval(c,276,73,18,14,0,0xfffdf6e3);
                oval(c,300,75,15,12,0,0xfffdf6e3);
                oval(c,50,45,43,9,0,0xfffdf6e3);
                oval(c,62,39,19,12,0,0xfffdf6e3);
            } else {
                box(c,272,27,343,119,4,0xff986a42);
                box(c,277,32,338,114,2,CREAM);
                curve(c,305,105,300,83,311,60,2,0xff567747);
                oval(c,296,81,12,5,21,0xff91a264);
                oval(c,314,91,11,5,-27,0xff527b4e);
                for (int i=0;i<6;i++) oval(c,311,58,6,16,i*30,Color.WHITE);
                dot(c,311,58,6,0xffde9d38);
            }
        }

        private void collar(Canvas c,int color) {
            box(c,122,160,227,191,15,color);
            switch (look) {
                case 1 -> {
                    triangle(c,125,177,223,177,164,218,color);
                    line(c,134,182,165,212,1.6f,0xffffdc8f);
                    line(c,165,212,214,181,1.6f,0xffffdc8f);
                    for (int i=0;i<5;i++) dot(c,149+i*11,186,2.1f,CREAM);
                    dot(c,166,200,2.3f,CREAM);
                }
                case 2 -> {
                    for (int side : new int[]{-1,1}) {
                        oval(c,175+side*16,187,19,13,-side*18,0xff397382);
                        oval(c,175+side*13,186,10,5,-side*20,0xff87bec0);
                        line(c,175,190,175+side*13,206,7,0xff407484);
                    }
                    dot(c,175,188,9,0xff235363);
                    dot(c,174,186,5,0xff83c4bf);
                }
                case 3 -> {
                    dot(c,175,192,14,0xff493657);
                    heart(c,175,192,.76f);
                }
                case 4 -> {
                    for (int i=0;i<5;i++) oval(c,198,187,5,14,i*36,Color.WHITE);
                    dot(c,198,187,6,0xffe6a333);
                }
                default -> {
                    dot(c,175,193,10,0xffde9c36);
                    dot(c,175,192,7,0xffffd272);
                }
            }
        }

        private void puppy(Canvas c) {
            int[] palette = PALETTES[look];
            sky(c,palette[0],palette[1]);
            backdrop(c);
            box(c,0,200,360,320,0,0xffdcaf82);
            box(c,0,192,360,203,0,0xffbc8b66);
            for (int j=0; j<4; j++) line(c,0,222+j*31,360,222+j*31,1,0xffc8956f);
            for (int j=0; j<9; j++) {
                oval(c,32+19*wave(j*4),112+18*wave(j),9,26,j*14-60,
                        j%2==0?0xff698663:0xff91a373);
            }
            box(c,9,129,58,185,10,0xffab684e);
            box(c,5,128,62,140,3,0xffc47a57);
            oval(c,177,262,156,47,0,palette[2]);
            oval(c,177,261,148,41,0,0xfff1d8ae);
            oval(c,177,261,140,35,0,palette[3]);
            if (look!=0) {
                for (int i=0;i<13;i++) {
                    int x=57+i*20;
                    float y=291-(x-177)*(x-177)*.00115f;
                    if (look%2==0) oval(c,x,y,5,1.9f,i%2==0?25:-25,0xdffff1c3);
                    else dot(c,x,y,2.3f,0xdffff1c3);
                }
            }
            oval(c,179,255,105,23,0,0x32663415);
            float happy = stroking ? 1 : wave(phase*3.14159f);
            float wag = action == 4 ? 0 : 17*happy*wave(phase*28);
            float sleep = action == 4 ? phase : 0;
            int caramel=palette[5], light=palette[4], milk=palette[7];
            c.save();
            boolean reflected = look==1 || look==3;
            if (reflected) { c.translate(350,0); c.scale(-1,1); }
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
            collar(c,palette[8]);
            float nod = action==1 || action==2 ? happy*(13+5*wave(phase*26)) : sleep*30;
            c.save();
            c.translate(175,106+nod);
            float tilt = TILT[look]*(1-sleep);
            c.rotate(stroking ? (fingerX-175)*(reflected ? -.09f : .09f)
                    : tilt+(action==3 ? -9 : 8)*happy+sleep*10);
            for (int side : new int[]{-1,1}) {
                oval(c,side*71,0,29,look==1 ? 62 : 53,-28*side+wag*.6f,palette[6]);
                oval(c,side*79,6,17,look==1 ? 43 : 37,-25*side+wag*.6f,caramel);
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
                    float gaze = action==3 ? 3*wave(phase*9) : 0;
                    oval(c,x+gaze,4,8,10,0,INK);
                    dot(c,x-2+gaze,0,2.7f,Color.WHITE);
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

        // Small painted tools share the same palette as the conservatory.
        private BitmapDrawable icon(int tool) {
            int w=a.dp(44), h=a.dp(34);
            Bitmap bitmap=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
            Canvas c=new Canvas(bitmap);
            c.scale(w/44f,h/34f);
            oval(c,22,31,17,2,0,0x35393118);
            if (tool==0) {
                ring(c,34,19,7,3.8f,0xff265a59);
                curve(c,15,12,23,-4,30,12,3,0xff709fa0);
                line(c,17,24,5,11,5,0xff367877);
                line(c,17,22,5,11,2,0xff79bcb1);
                line(c,3,13,8,7,4,0xffa06833);
                box(c,12,11,34,30,4,0xff397678);
                box(c,15,12,30,29,4,0xff65a99e);
                box(c,11,10,35,14,2,0xff9fcec1);
                line(c,14,25,32,25,1.4f,0xffffd896);
                oval(c,23,20,4,2,-30,0xfffef5c5);
                oval(c,4,19,1.5f,2.4f,8,0xff70bbda);
                oval(c,8,24,1.5f,2.4f,8,0xff70bbda);
            } else if (tool==1) {
                box(c,10,3,34,31,4,0xffa9683e);
                box(c,12,5,31,30,3,0xffdca268);
                box(c,9,2,35,7,2,0xfff7ce8c);
                line(c,13,8,31,8,1.2f,0xffa56344);
                dot(c,22,19,9,0xffffeabe);
                line(c,22,25,22,18,1.6f,0xff406343);
                oval(c,19,18,4,2,35,0xff7c9f49);
                oval(c,25,16,4,2,-42,0xff427545);
                dot(c,35,29,2.3f,0xffcc8c53);
                dot(c,40,30,1.8f,0xffb67942);
                dot(c,37,25,1.6f,0xfff1bc72);
            } else {
                c.save(); c.rotate(-9,21,21);
                box(c,5,11,39,30,4,0xffb5744b);
                box(c,5,11,39,27,4,0xffeda765);
                box(c,6,6,37,22,4,0xfff7d88e);
                line(c,11,7,11,21,2.2f,0xffc97e44);
                line(c,15,7,15,21,1.1f,0xffc97e44);
                for (int k=0;k<5;k++) line(c,18+k*3,19,19+k*3,19,1,0xffa97045);
                c.restore();
                sparkle(c,36,7,6,0xff80964d);
                sparkle(c,29,10,3,Color.WHITE);
            }
            BitmapDrawable result = new BitmapDrawable(a.getResources(),bitmap);
            result.setBounds(0,0,w,h);
            return result;
        }

        private void windowsill(Canvas c) {
            Conservatory.draw(c,a.art.get(2),garden,selected,action,phase);
        }
    }
}
