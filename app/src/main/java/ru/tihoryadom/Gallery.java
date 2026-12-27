package ru.tihoryadom;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.io.IOException;
import java.io.InputStream;

/** Public-domain reproductions are bundled with the app. See ART.md. */
final class Gallery {
    private static final String[] ASSETS = {"sisters", "sea", "peach", "park", "piano", "vineyard", "wheat", "irises", "bridge", "farm"};
    private static final String[] CAPTIONS = {
        "Пьер Огюст Ренуар · «Две сестры (На террасе)», 1881",
        "Клод Моне · «Терраса в Сент-Адресс», 1867",
        "Валентин Серов · «Девочка с персиками», 1887",
        "Жорж Сёра · «Воскресный день на острове Гранд-Жатт», 1884–1886",
        "Пьер Огюст Ренуар · «Девушки за фортепиано», 1892",
        "Винсент Ван Гог · «Красные виноградники в Арле», 1888",
        "Винсент Ван Гог · «Пшеничное поле с кипарисами», 1889",
        "Винсент Ван Гог · «Ирисы», 1889",
        "Винсент Ван Гог · «Мост Ланглуа в Арле», 1888",
        "Винсент Ван Гог · «Ферма в Провансе», 1888"
    };
    private final MainActivity a;
    android.app.Dialog viewer;
    private final boolean colors;
    private final TextView[] chips = new TextView[5];
    ArtView view;
    Shades shades;
    int painting, step;
    private int found;
    private TextView prompt;
    private Button clue, skip;
    private boolean hinted;

    Gallery(MainActivity activity, boolean colors) {
        this.a = activity;
        this.colors = colors;
    }

    void open() {
        a.page(colors ? "Цвета на картине" : "Найди меня", a::choose);
        int offset = colors ? Details.SETS.length : 0;
        int length = colors ? ASSETS.length-offset : Details.SETS.length;
        String rotation = colors ? "palette.next" : "gallery.next";
        try { painting = offset+Math.floorMod(Integer.parseInt(a.read(rotation)),length); }
        catch(NumberFormatException first) { painting = offset; }
        Bitmap art;
        try (InputStream input = a.getAssets().open(ASSETS[painting]+".jpg")) {
            art = BitmapFactory.decodeStream(input);
            if (art == null) throw new IOException("Image");
        } catch (IOException e) {
            a.card("Не получилось открыть картину. Можно выбрать другую практику.");
            a.button("К практикам", a::choose);
            return;
        }
        step = found = 0;
        hinted = false;
        prompt = a.label("",18);
        prompt.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        if (colors) {
            shades = new Shades(art);
            LinearLayout row = new LinearLayout(a);
            a.add(row, -2);
            for (int i=0; i<chips.length; i++) {
                TextView chip = chips[i] = new TextView(a);
                chip.setTextSize(17);
                int tint = shades.tint(i);
                chip.setTextColor(android.graphics.Color.luminance(tint) < .18f ? 0xffffffff : 0xff211d16);
                final int slot=i;
                chip.setFocusable(true);
                chip.setOnClickListener(v -> showColor(slot));
                chip.setGravity(Gravity.CENTER);
                chip.setMinHeight(a.dp(48));
                chip.setBackground(a.shape(tint, 14, 0xfffcfbf2));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,-2,1);
                lp.setMargins(a.dp(2),0,a.dp(2),0);
                row.addView(chip, lp);
            }
            counts();
        }
        a.save(rotation,Integer.toString((painting-offset+1)%length));
        view = new ArtView(a, art, this::tap);
        a.add(view,-2);
        TextView caption = a.label(CAPTIONS[painting],14);
        caption.setGravity(Gravity.CENTER);
        caption.setTextColor(0xff49513c);
        caption.setTypeface(Typeface.SERIF,Typeface.ITALIC);

        LinearLayout row = new LinearLayout(a);
        a.add(row,-2);
        Button zoom=control(row,"Увеличить","Увеличить картину на весь экран",2.5f,()->{
            viewer = ArtLightbox.show(a,view,prompt,CAPTIONS[painting],this::hint);
        });
        zoom.setTextColor(0xffffffff);
        zoom.setBackground(a.shape(QuietActivity.MOSS,16,0));
        a.onLeave(()->{ if(viewer!=null && viewer.isShowing())viewer.dismiss(); });
        control(row,"Целиком","Показать всю картину",2,()->view.zoom(1));
        clue = control(row,"Подсказка","Подсказка",2.4f,this::hint);
        if (!colors) skip = a.soft("Пропустить деталь",()->next(false));
        a.button("Завершить упражнение",a::finishExercise);
        a.label("Коснись дважды или разведи два пальца, чтобы приблизить картину. Её можно двигать.",15);
        if (colors) {
            prompt.setText(shades.task()+" Касайся картины в любом порядке.");
            a.say(shades.task()+" Касайся картины в любом порядке.");
            a.text("Нажми на цвет над картиной, чтобы увидеть, где найти этот оттенок.");
        } else ask();
    }

    private Button control(LinearLayout row,String text,String label,float weight,Runnable action) {
        Button b = new Button(a);
        b.setMinWidth(0);
        b.setMinimumWidth(0);
        b.setMinHeight(a.dp(48));
        b.setAllCaps(false);
        b.setTextSize(weight==1 ? 22 : 14);
        b.setText(text);
        b.setContentDescription(label);
        b.setTextColor(QuietActivity.INK);
        b.setStateListAnimator(null);
        b.setBackground(a.shape(QuietActivity.PALE,16,0xffffffff));
        b.setPadding(0,a.dp(4),0,a.dp(4));
        b.setOnClickListener(v -> action.run());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,-2,weight);
        lp.setMargins(a.dp(2),0,a.dp(2),0);
        row.addView(b,lp);
        return b;
    }

    private void guide(String line) {
        prompt.setText(line);
        a.say(line);
    }

    private void counts() {
        for (int i=0; i<chips.length; i++) {
            chips[i].setText(shades.count[i]+" / "+Shades.GOAL[i]);
            chips[i].setContentDescription(shades.name(i)+". Найдено "+shades.count[i]+" из "+Shades.GOAL[i]);
        }
    }

    private void ask() {
        Details[] items = Details.SETS[painting];
        String line = (step>0 && found==step ? "Отлично! " : "")+"Найди "+items[step].name+".";
        prompt.setText((step+1)+" из "+items.length+"   ·   "+line);
        a.say(line+" Коснись этой детали на картине.");
    }

    private void next(boolean accepted) {
        Details[] items = Details.SETS[painting];
        if (step >= items.length) return;
        if (accepted) {
            Details detail = items[step];
            view.mark(detail.x,detail.y,QuietActivity.MOSS);
            found++;
        }
        view.hint(-1,-1);
        view.zoom(1);
        hinted = false;
        clue.setText("Подсказка");
        clue.setContentDescription("Подсказка");
        if (++step < items.length) ask();
        else {
            clue.setVisibility(View.GONE);
            skip.setVisibility(View.GONE);
            guide(found == items.length ? "Все детали найдены! "+a.praise.found()
                : "Мы рассмотрели картину. Можно побыть здесь ещё немного.");
        }
    }

    private boolean showColor(int i) {
        float[] p=shades.hint(i);
        if(p==null){
            guide(shades.name(i)+". Этот цвет уже собран.");
            return false;
        }
        view.zoom(1);
        view.zoom(2);
        view.hint(p[0],p[1]);
        guide(shades.name(i)+". Коснись центра кружка.");
        return true;
    }

    void hint() {
        if (colors) {
            for (int i=0; i<chips.length; i++) {
                if (shades.count[i]<Shades.GOAL[i] && showColor(i)) return;
            }
        } else if (step < Details.SETS[painting].length) {
            Details d = Details.SETS[painting][step];
            if (hinted) {
                view.zoom(1);
                view.zoom(2);
                view.hint(d.x,d.y);
            } else {
                view.zoom(1);
                clue.setText("Показать");
                clue.setContentDescription("Показать деталь на картине");
                hinted = true;
            }
            guide("Найди "+d.name+". "+d.clue);
        }
    }

    private void tap(float x,float y) {
        if (!colors) {
            Details[] items = Details.SETS[painting];
            if (step >= items.length) return;
            if (items[step].hit(x,y)) next(true);
            else guide("Поищем ещё. Найди "+items[step].name+".");
            return;
        }
        if (shades.remaining()==0) return;
        int group = shades.pick(x,y);
        if (group < 0) {
            guide(group == -2 ? "Такой оттенок уже есть. Попробуй чуть светлее или темнее."
                : group == -3 ? "Этот цвет уже собран. Поищем другой?"
                : "Здесь смешаны краски. Попробуй коснуться другого участка.");
            return;
        }
        view.hint(-1,-1);
        view.mark(x,y,shades.lastColor);
        counts();
        if (shades.remaining() == 0) {
            clue.setVisibility(View.GONE);
            guide("Все 15 оттенков найдены! "+a.praise.found());
        } else guide(shades.name(group)+" · "+shades.count[group]+" из "+Shades.GOAL[group]+". Поищем ещё один оттенок?");
    }
}
