package ru.tihoryadom;

import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Five illustrated pages, each with fifteen whole objects and no pixel sampling. */
final class Coloring {
    static final int[] GOALS={5,4,3,2,1};
    private static final String[] TASKS={"Найди красные предметы","Найди синие предметы",
        "Найди зелёные предметы","Найди жёлтые предметы","Найди белый предмет"};
    private final MainActivity a;
    private final Chime chime=new Chime();
    private final TextView[] chips=new TextView[5];
    private final int[] counts=new int[5];
    private final boolean[] found=new boolean[ColoringPage.COUNT];
    private TextView prompt;
    private Button clue,finish;
    private int current;
    int scene,total,tones;
    ColoringPage page;

    Coloring(MainActivity a){this.a=a;}

    void open(){
        a.page("Цвета на картинке",a::choose);
        a.enableChimes();
        try {scene=Math.floorMod(Integer.parseInt(a.read("palette.next")),5);}
        catch(NumberFormatException first){scene=0;}
        java.util.Arrays.fill(counts,0);
        java.util.Arrays.fill(found,false);
        current=total=tones=0;
        prompt=a.label(TASKS[0],20);
        prompt.setTypeface(Typeface.DEFAULT_BOLD);
        prompt.setGravity(Gravity.CENTER);
        prompt.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        LinearLayout row=new LinearLayout(a);
        row.setGravity(Gravity.CENTER);
        a.add(row,-2);
        for(int i=0;i<chips.length;i++){
            int group=i;
            TextView chip=chips[i]=new TextView(a);
            chip.setMinHeight(a.dp(48));
            chip.setGravity(Gravity.CENTER);
            chip.setTextSize(17);
            chip.setTextColor(i<2 ? 0xffffffff : 0xff102018);
            chip.setTypeface(Typeface.DEFAULT_BOLD);
            chip.setFocusable(true);
            chip.setSoundEffectsEnabled(false);
            chip.setOnClickListener(v->{
                if(counts[group]<GOALS[group]){
                    current=group;
                    page.hint(-1);
                    update();
                    a.say(TASKS[group]);
                }
            });
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);
            lp.setMargins(a.dp(2),0,a.dp(2),0);
            row.addView(chip,lp);
        }
        page=new ColoringPage(a,scene,this::select);
        a.add(page,-2);
        a.save("palette.next",Integer.toString((scene+1)%5));
        clue=a.soft("Показать один предмет",this::hint);
        finish=a.button("Завершить упражнение",a::finishExercise);
        a.label("Коснись предмета на рисунке. Чтобы искать другой цвет, нажми на него над картинкой.",15);
        update();
        a.onLeave(chime::close);
        a.say("Найди пять красных предметов и коснись каждого. Можно выбрать другой цвет над картинкой.");
    }

    private void update(){
        for(int i=0;i<chips.length;i++){
            TextView chip=chips[i];
            boolean done=counts[i]==GOALS[i];
            boolean active=i==current && !done;
            chip.setText(done ? "✓" : counts[i]+" / "+GOALS[i]);
            chip.setContentDescription(ColoringPage.NAMES[i]+". Найдено "+counts[i]+" из "+GOALS[i]);
            chip.setSelected(active);
            chip.setEnabled(!done);
            android.graphics.drawable.GradientDrawable bg=a.shape(ColoringPage.COLORS[i],15,0);
            bg.setStroke(a.dp(active?3:1),active?0xff302f25:0x60302f25);
            chip.setBackground(bg);
        }
        if(total<found.length)prompt.setText(TASKS[current]);
    }

    void hint(){
        for(int i=0;i<found.length;i++){
            if(!found[i] && ColoringPage.group(i)==current){page.hint(i);return;}
        }
    }

    private void select(int i){
        if(found[i] || ColoringPage.group(i)!=current || !page.isShown())return;
        found[i]=true;
        page.mark(i);
        total++;
        counts[current]++;
        if(a.soundEnabled() && chime.play())tones++;
        boolean complete=total==found.length;
        if(!complete){
            while(counts[current]==GOALS[current])current=(current+1)%counts.length;
        }
        update();
        if(complete){
            String words="Все цвета найдены! "+a.praise.found();
            prompt.setText(words);
            prompt.setTag("success");
            clue.setVisibility(View.GONE);
            finish.setText("Как я сейчас?");
            a.later(700,()->a.say(words));
        }
    }
}
