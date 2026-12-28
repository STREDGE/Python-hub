package ru.tihoryadom;

import android.animation.ValueAnimator;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Shader;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;
import android.view.ViewGroup;
import android.view.Gravity;
import android.view.animation.LinearInterpolator;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.Arrays;
import java.util.Random;

/** A short match-three practice. All state resolves before the optional visual transition. */
final class Triples {
    private static final int N = 6, SIZE = N*N, GOAL = 9;
    private static final String[] NAMES = CompanionArt.NAMES;
    private static final String NEXT_THEME = "triples.theme.next";
    private static final class Theme {
        final String name;
        final int top, bottom;

        Theme(String name, int top, int bottom) {
            this.name = name;
            this.top = top;
            this.bottom = bottom;
        }
    }

    // The palette changes between visits. Every board uses the same four friends.
    private static final Theme[] THEMES = {
        new Theme("Утренний сад",     0xffa4b489, 0xff49673c),
        new Theme("Морской берег",    0xff8bc4ca, 0xff326e80),
        new Theme("Лавка чудес",       0xffcf9a87, 0xff894e59),
        new Theme("Подводный дворец", 0xff6abcb2, 0xff266961),
        new Theme("Звёздная поляна",   0xffaaa1cb, 0xff534a79)
    };
    private Theme theme = THEMES[0];
    private static final String INTRO = "Коснись двух соседей, чтобы поменять их местами. Собери по три одинаковых героя в ряд по горизонтали или вертикали.";
    private static final String PRAISE = "Девять групп! Как здорово у тебя получилось!";
    private static final int SWAP_MS = 165, MATCH_MS = 450, EXTRA_MS = 330;
    private final MainActivity a;
    private final Random random = new Random();
    private final int[] cells = new int[SIZE];
    private static final class Wave {
        final int[] pieces = new int[SIZE], source = new int[SIZE];
        final boolean[] gone = new boolean[SIZE];
    }
    private final Wave[] waves = {new Wave(), new Wave(), new Wave(), new Wave()};
    private int waveCount, from, to;
    private Progress progress;
    private TextView score;
    private int selected = -1, collected;
    private int[] suggested;
    private Board board;
    private TextView message;
    private Button hint;
    private ValueAnimator motion;
    private float elapsed = -1;

    Triples(MainActivity activity) {
        a = activity;
    }

    void open() {
        a.practicePage("Три в ряд", a::choose, "care");
        int index;
        try {
            index = Math.floorMod(Integer.parseInt(a.read(NEXT_THEME)), THEMES.length);
        } catch (NumberFormatException firstPlay) {
            index = 0;
        }
        theme = THEMES[index];
        a.save(NEXT_THEME, Integer.toString((index + 1) % THEMES.length));
        TextView title = a.label(theme.name, 16);
        title.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        title.setLetterSpacing(.035f);
        title.setTextColor(theme.bottom);
        collected = 0;
        selected = -1;
        suggested = null;
        fill();
        Guide.note(a,null,INTRO).setTextSize(19);
        LinearLayout row = new LinearLayout(a);
        row.setGravity(Gravity.CENTER_VERTICAL);
        score = new TextView(a);
        score.setTextColor(0xff365332);
        score.setTextSize(16);
        score.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        score.setPadding(0, 0, a.dp(14), 0);
        row.addView(score, -2, -2);
        progress = new Progress();
        row.addView(progress, new LinearLayout.LayoutParams(0, a.dp(18), 1f));
        a.add(row, -2);
        board = new Board();
        a.add(board, -2);
        message = a.card("");
        message.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        hint = a.soft("Показать ход", this::suggest);
        Guide.rail(a,hint,a.soft("Повтор",()->a.say(INTRO)),a.button("Завершить упражнение", a::finishExercise));
        a.onLeave(this::stop);
        display("Собери девять рядов. Можно закончить в любой момент.");
        a.say(theme.name + ". " + INTRO);
    }

    int groups() {
        return collected;
    }

    // Start with varied placements. A B A above another A guarantees a move on a dead board.
    private void fill() {
        place(false);
        if (firstMove() == null) place(true);
    }

    private void place(boolean guarantee) {
        int first = random.nextInt(NAMES.length);
        for (int i = 0; i < SIZE; i++) {
            int value = random.nextInt(NAMES.length);
            if (guarantee && (i == 0 || i == 2 || i == N + 1)) value = first;
            if (guarantee && i == 1 && value == first) value = (first + 1) % NAMES.length;
            while ((i%N >= 2 && cells[i-1] == value && cells[i-2] == value) ||
                    (i >= 2*N && cells[i-N] == value && cells[i-2*N] == value)) {
                value = (value + 1) % NAMES.length;
            }
            cells[i] = value;
        }
        // Rotate or reflect the starting pattern to vary its position.
        int turns = random.nextInt(4);
        for (int t = 0; t < turns; t++) {
            int[] copy = cells.clone();
            for (int i = 0; i < SIZE; i++) cells[i] = copy[(N-1-i%N)*N + i/N];
        }
    }

    private void swap(int x, int y) {
        int temp = cells[x];
        cells[x] = cells[y];
        cells[y] = temp;
    }

    private boolean runAt(int i) {
        for (int step : new int[]{1, N}) {
            int position = step == 1 ? i%N : i/N;
            int count = 1;
            for (int j = 1; j <= position && cells[i-j*step] == cells[i]; j++) count++;
            for (int j = 1; j < N-position && cells[i+j*step] == cells[i]; j++) count++;
            if (count >= 3) return true;
        }
        return false;
    }

    private boolean legal(int from, int to) {
        if (cells[from] == cells[to]) return false;
        swap(from, to);
        boolean valid = runAt(from) || runAt(to);
        swap(from, to);
        return valid;
    }

    int[] firstMove() {
        if (collected >= GOAL) return null;
        for (int i = 0; i < SIZE; i++) {
            if (i%N < N-1 && legal(i, i+1)) return new int[]{i, i+1};
            if (i < SIZE-N && legal(i, i+N)) return new int[]{i, i+N};
        }
        return null;
    }

    // Count each maximal line once. Crossing lines share one removed tile.
    private int mark(boolean[] gone) {
        int count = 0;
        Arrays.fill(gone, false);
        for (int step : new int[]{1, N}) {
            for (int line = 0; line < N; line++) {
                int start = step == 1 ? line*N : line;
                for (int i = 0; i < N;) {
                    int j = i + 1;
                    while (j < N && cells[start+j*step] == cells[start+i*step]) j++;
                    if (j-i >= 3) {
                        count++;
                        for (int k = i; k < j; k++) gone[start+k*step] = true;
                    }
                    i = j;
                }
            }
        }
        return count;
    }

    private void drop(Wave wave) {
        boolean[] gone = wave.gone;
        int[] source = wave.source;
        for (int col = 0; col < N; col++) {
            int dest = SIZE-N+col;
            for (int i = dest; i >= 0; i -= N) {
                if (gone[i]) continue;
                cells[dest] = cells[i];
                source[dest] = i;
                dest -= N;
            }
            while (dest >= 0) {
                cells[dest] = random.nextInt(NAMES.length);
                source[dest] = -1;
                dest -= N;
            }
        }
    }

    private String location(int i) {
        return NAMES[cells[i]] + ", ряд " + (i/N+1) + ", столбец " + (i%N+1);
    }

    private void display(String words) {
        for (int i = 0; i < SIZE; i++) {
            View tile = board.getChildAt(i);
            String mark = isHint(i) ? ", подсказка" : "";
            tile.setContentDescription(location(i) + mark);
            tile.setSelected(i == selected);
            tile.setEnabled(collected < GOAL);
        }
        score.setText(collected + " из " + GOAL + " групп");
        progress.invalidate();
        if (collected == GOAL) {
            message.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
            message.setBackground(a.shape(0xffe6eed3, 21, 0xffc7d6a5));
        }
        message.setText(words);
        board.invalidate();
    }

    private boolean isHint(int i) {
        return suggested != null && (suggested[0] == i || suggested[1] == i);
    }

    private void suggest() {
        stop();
        selected = -1;
        suggested = firstMove();
        if (suggested == null) return;
        String note = "Поменяй этих двоих местами. " + location(suggested[0]) + ". "
                + location(suggested[1]) + ".";
        display(note);
        a.say(note);
    }

    void tap(int i) {
        if (i < 0 || i >= SIZE || collected >= GOAL) return;
        stop();
        int other = selected;
        if (i == other) {
            selected = -1;
            suggested = null;
            display("Можно выбрать другую пару.");
            return;
        }
        if (other < 0 || Math.abs(i%N-other%N) + Math.abs(i/N-other/N) != 1) {
            selected = i;
            if (!isHint(i)) suggested = null;
            display(NAMES[cells[i]] + ". Теперь коснись соседа.");
            a.say(NAMES[cells[i]] + ". Выбери соседа.");
            return;
        }
        selected = -1;
        suggested = null;
        if (!legal(other, i)) {
            String note = "Оставим их на месте. Можно попробовать другую пару.";
            display(note);
            a.say(note);
            return;
        }
        from = other;
        to = i;
        swap(from, to);

        // Score only the first board produced by this move. Cascades are visual rewards.
        waveCount = 0;
        int manual = 0;
        for (Wave wave : waves) {
            int runs = mark(wave.gone);
            if (runs == 0) break;
            if (waveCount == 0) {
                manual = runs;
                collected = Math.min(GOAL, collected + runs);
            }
            System.arraycopy(cells, 0, wave.pieces, 0, SIZE);
            drop(wave);
            waveCount++;
        }
        // Keep even a very long cascade short, and never leave an unsolvable board.
        boolean shuffled = (waveCount == waves.length && mark(new boolean[SIZE]) > 0)
                || (collected < GOAL && firstMove() == null);
        if (shuffled) {
            fill();
            Wave last = waves[waveCount - 1];
            Arrays.fill(last.gone, true);
            Arrays.fill(last.source, -1);
        }
        String note;
        if (collected == GOAL) {
            hint.setVisibility(View.GONE);
            note = PRAISE;
        } else if (shuffled) {
            note = "Получилось! На поле появились новые ходы.";
        } else if (manual > 1) {
            note = "Сразу несколько групп за один ход! Как здорово.";
        } else {
            note = "Получилось! Можно спокойно поискать следующую группу.";
        }
        display(note);
        if(collected==GOAL)a.goalReached(PRAISE,1350);
        else a.say(note);
        if (!ValueAnimator.areAnimatorsEnabled()) return;
        int duration = SWAP_MS + MATCH_MS + (waveCount-1)*EXTRA_MS;
        motion = ValueAnimator.ofFloat(0, duration);
        motion.setDuration(duration);
        motion.setInterpolator(new LinearInterpolator());
        motion.addUpdateListener(v -> {
            elapsed = (float) v.getAnimatedValue();
            board.invalidate();
        });
        motion.start();
    }

    private void stop() {
        if (motion != null) {
            motion.cancel();
            motion.removeAllUpdateListeners();
            motion = null;
        }
        elapsed = -1;
        if (board != null) board.invalidate();
    }

    private final class Progress extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        Progress() {
            super(a);
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        }

        @Override protected void onDraw(Canvas c) {
            float step = getWidth()/(float) GOAL;
            float mid = getHeight()/2f, r = Math.min(mid*.73f, step*.34f);
            for (int i = 0; i < GOAL; i++) {
                float x = (i+.5f)*step;
                p.setColor(i < collected ? 0xff4b683b : 0xffc7cfad);
                c.drawCircle(x, mid, r, p);
                if (i < collected) {
                    p.setColor(0xffc9e39c);
                    c.drawCircle(x-r*.28f, mid-r*.29f, r*.28f, p);
                } else {
                    p.setColor(0xfff6f5e4);
                    c.drawCircle(x, mid, r*.70f, p);
                }
            }
        }
    }

    private final class Board extends ViewGroup {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private final LinearGradient tray = new LinearGradient(0,0,180,360,
                theme.top,theme.bottom,Shader.TileMode.CLAMP);
        private final RectF rect = new RectF();
        private int size, left;
        private final Bitmap[] figures=new Bitmap[NAMES.length];
        private static final int MOSS = 0xff365e40;

        Board() {
            super(a);
            setTag("friends-board");
            for(int i=0;i<figures.length;i++)figures[i]=a.art.get(i).tile();
            setWillNotDraw(false);
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeJoin(Paint.Join.ROUND);
            for (int i = 0; i < SIZE; i++) {
                final int index = i;
                View tile = new View(a) {
                    @Override public CharSequence getAccessibilityClassName() {
                        return Button.class.getName();
                    }
                };
                tile.setFocusable(true);
                tile.setOnClickListener(v -> tap(index));
                tile.setOnFocusChangeListener((v, focused) -> invalidate());
                addView(tile, new LayoutParams(1,1));
            }
        }

        @Override protected void onMeasure(int ws, int hs) {
            int width = MeasureSpec.getSize(ws);
            size = resolveSize(Math.min(width, a.dp(410)), hs);
            left = (width-size)/2;
            setMeasuredDimension(width, size);
            int spec = MeasureSpec.makeMeasureSpec(size/N, MeasureSpec.EXACTLY);
            for (int i = 0; i < SIZE; i++) getChildAt(i).measure(spec, spec);
        }

        @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
            for (int i = 0; i < SIZE; i++) {
                int col = i%N, row = i/N;
                getChildAt(i).layout(left + size*col/N, size*row/N,
                        left + size*(col+1)/N, size*(row+1)/N);
            }
        }

        @Override protected void onDraw(Canvas c) {
            float unit = size / (N * 60f);
            c.save();
            c.translate(left, 0);
            c.scale(unit, unit);
            c.clipRect(0, 0, N*60, N*60);
            p.setStyle(Paint.Style.FILL);
            p.setShader(tray);
            p.setColor(0xffffffff);
            c.drawRoundRect(0,0,360,360,17,17,p);
            p.setShader(null);
            for (int i = 0; i < SIZE; i++) {
                float x = 30 + 60*(i%N), y = 30 + 60*(i/N);
                p.setColor((i%N+i/N)%2==0?0xfff8efdb:0xfff1e4ca);
                c.drawRoundRect(x-28,y-28,x+28,y+28,12,12,p);
                boolean chosen = i == selected, clue = isHint(i);
                if (chosen || clue || getChildAt(i).isFocused()) {
                    rect.set(x-26,y-27,x+26,y+25);
                    p.setColor(chosen ? 0xffcde7a4 : clue ? 0xffffe095 : 0xffddecfd);
                    c.drawRoundRect(rect, 12,12,p);
                    p.setStyle(Paint.Style.STROKE);
                    p.setStrokeWidth(3.2f);
                    p.setColor(chosen ? MOSS : clue ? 0xffa55912 : 0xff355874);
                    c.drawRoundRect(rect,12,12,p);
                    p.setStyle(Paint.Style.FILL);
                }
            }
            if (elapsed < 0 || elapsed >= SWAP_MS + MATCH_MS + (waveCount - 1)*EXTRA_MS) {
                pieces(c, cells);
            } else if (elapsed < SWAP_MS) {
                float t = ease(elapsed/SWAP_MS);
                for (int i = 0; i < SIZE; i++) {
                    int start = i == from ? to : i == to ? from : i;
                    float x = 30+60*(start%N + t*(i%N-start%N));
                    float y = 30+60*(start/N + t*(i/N-start/N));
                    stamp(c,waves[0].pieces[i],x,y,1);
                }
            } else {
                float ms = elapsed - SWAP_MS;
                int wave = ms < MATCH_MS ? 0 : 1 + (int)((ms-MATCH_MS)/EXTRA_MS);
                float t = wave == 0 ? ms/MATCH_MS : (ms-MATCH_MS-(wave-1)*EXTRA_MS)/EXTRA_MS;
                cascade(c,wave,t);
            }
            c.restore();
        }

        private float ease(float t) { return t*t*(3-2*t); }

        private void pieces(Canvas c, int[] values) {
            for (int i = 0; i < SIZE; i++) stamp(c,values[i],30+60*(i%N),30+60*(i/N),1);
        }

        private void cascade(Canvas c, int step, float phase) {
            Wave wave = waves[step];
            int[] next = step + 1 == waveCount ? cells : waves[step+1].pieces;
            float t = ease(Math.max(0, (phase-.38f)/.62f));
            for (int i = 0; i < SIZE; i++) {
                float x = 30+60*(i%N), y = 30+60*(i/N);
                if (phase < .38f) {
                    float scale = wave.gone[i] ? 1 - ease(phase/.38f) : 1;
                    stamp(c, wave.pieces[i], x, y, scale);
                } else if (wave.source[i] < 0) {
                    stamp(c, next[i], x, y-18*(1-t), t);
                } else {
                    stamp(c, next[i], x, y-60*(i/N-wave.source[i]/N)*(1-t), 1);
                }
            }
        }

        private void stamp(Canvas c, int kind, float x, float y, float scale) {
            float half = 30*scale;
            rect.set(x-half, y-half, x+half, y+half);
            c.drawBitmap(figures[kind],null,rect,p);
        }
    }
}
