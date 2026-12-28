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
    private static final String[] ASSETS = {"sisters", "sea", "peach", "park", "piano"};
    private static final String[] CAPTIONS = {
        "Пьер Огюст Ренуар · «Две сестры (На террасе)», 1881",
        "Клод Моне · «Терраса в Сент-Адресс», 1867",
        "Валентин Серов · «Девочка с персиками», 1887",
        "Жорж Сёра · «Воскресный день на острове Гранд-Жатт», 1884–1886",
        "Пьер Огюст Ренуар · «Девушки за фортепиано», 1892"
    };
    private final MainActivity a;
    android.app.Dialog viewer;
    ArtView view;
    int painting, step;
    private int found;
    private TextView prompt;
    private Button clue, skip;
    private boolean hinted;

    Gallery(MainActivity activity) {
        this.a = activity;
    }

    void open() {
        a.practicePage("Найди меня", a::choose,"look");
        int length = Details.SETS.length;
        String rotation = "gallery.next";
        try { painting = Math.floorMod(Integer.parseInt(a.read(rotation)),length); }
        catch(NumberFormatException first) { painting = 0; }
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
        prompt = Guide.note(a,null,"");
        prompt.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        a.save(rotation,Integer.toString((painting+1)%length));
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
        skip = a.soft("Пропустить деталь",()->next(false));
        Guide.rail(a,skip,a.soft("Повтор",()->a.say(prompt.getText().toString())),a.button("Завершить упражнение",a::finishExercise));
        a.label("Коснись дважды или разведи два пальца, чтобы приблизить картину. Её можно двигать.",15);
        ask();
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
            String words=found==items.length ? "Все детали найдены! "+a.praise.found()
                : "Спасибо, что уделяешь себе время. Мы рассмотрели картину.";
            prompt.setText(words);
            a.goalReached(words,950);
        }
    }

    void hint() {
        if (step < Details.SETS[painting].length) {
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
        Details[] items = Details.SETS[painting];
        if (step >= items.length) return;
        if (items[step].hit(x,y)) next(true);
        else guide("Поищем ещё. Найди "+items[step].name+".");
    }
}
