package ru.tihoryadom;

import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/** One visit, one motif, five fresh boards and a single diary entry. */
final class Coloring {
    static final int[] GOALS={5,4,3,2,1};
    private static final String[][] TASKS={
        {"5 красных квадратиков","4 жёлтых квадратика","3 розовых квадратика","2 зелёных квадратика","1 белый квадратик"},
        {"5 красных бантиков","4 жёлтых бантика","3 розовых бантика","2 зелёных бантика","1 белый бантик"},
        {"5 красных звёздочек","4 жёлтые звёздочки","3 розовые звёздочки","2 зелёные звёздочки","1 белую звёздочку"},
        {"5 красных цветочков","4 жёлтых цветочка","3 розовых цветочка","2 зелёных цветочка","1 белый цветочек"},
        {"5 красных бабочек","4 жёлтых бабочек","3 розовых бабочек","2 зелёных бабочек","1 белую бабочку"}
    };
    private final MainActivity a;
    private final Chime chime=new Chime();
    private final View[] progress=new View[5];
    private FrameLayout field;
    private TextView prompt, stage, remaining;
    private View sample;
    private Button clue,finish,next;
    private Together guest;
    private static final String[] CHEERS={"Как здорово получилось!","Отлично! Всё на месте.","Ура, все найдены!","Вот они! Ты молодец!"};
    int scene, round, found, total, tones;
    ColoringPage page;
    private boolean switching, ended;

    Coloring(MainActivity a){this.a=a;}

    void open(){
        a.page("",a::choose);
        a.enableChimes();
        try {scene=Math.floorMod(Integer.parseInt(a.read("palette.next")),TASKS.length);}
        catch(NumberFormatException first){scene=0;}
        a.save("palette.next",Integer.toString((scene+1)%TASKS.length));
        round=total=tones=0;
        ended=switching=false;
        LinearLayout title=new LinearLayout(a);
        title.setGravity(Gravity.CENTER_VERTICAL);
        TextView heading=label("Найди цвет",31,QuietActivity.INK);
        heading.setTypeface(Typeface.SERIF);
        if(android.os.Build.VERSION.SDK_INT>=28)heading.setAccessibilityHeading(true);
        title.addView(heading,new LinearLayout.LayoutParams(0,-2,1));
        boolean company=a.companions.current()!=null;
        if(company)heading.setTextSize(26);
        if(company){
            guest=new Together(a,"look");
            title.addView(guest,a.dp(80),a.dp(64));
        }
        a.add(title,-2);

        LinearLayout card=Guide.paper(a);
        LinearLayout status=new LinearLayout(a);
        stage=label("",15,0xff535936);
        remaining=label("",15,0xff535936);
        remaining.setGravity(Gravity.END);
        status.addView(stage,new LinearLayout.LayoutParams(0,-2,1));
        status.addView(remaining,new LinearLayout.LayoutParams(0,-2,1));
        card.addView(status,-1,-2);
        LinearLayout bar=new LinearLayout(a);
        bar.setPadding(0,a.dp(10),0,a.dp(16));
        for(int i=0;i<5;i++){
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,a.dp(5),1);
            if(i!=0)lp.leftMargin=a.dp(5);
            bar.addView(progress[i]=new View(a),lp);
        }
        card.addView(bar,-1,-2);
        LinearLayout task=new LinearLayout(a);
        task.setGravity(Gravity.CENTER_VERTICAL);
        sample=new View(a);
        sample.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        task.addView(sample,a.dp(27),a.dp(27));
        prompt=label("",21,0xff26381f);
        prompt.setLineSpacing(0,1.15f);
        prompt.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        prompt.setPadding(a.dp(10),0,0,0);
        prompt.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        task.addView(prompt,new LinearLayout.LayoutParams(0,-2,1));
        card.addView(task,-1,-2);

        next=a.button("Следующий цвет",()->{
            if(!switching || ended || round>=4)return;
            round++;
            showBoard();
        });
        next.setVisibility(View.GONE);
        field=new FrameLayout(a);
        a.add(field,-2);
        clue=a.soft("Подсказать",this::hint);
        finish=a.button("Завершить упражнение",()->{
            if(ended)return;
            ended=true;
            a.finishExercise();
        });
        Guide.rail(a,clue,a.soft("Повтор",()->a.say(prompt.getText().toString())),finish);
        a.onLeave(chime::close);
        showBoard();
    }

    private TextView label(String words,int sp,int color){
        TextView t=new TextView(a);
        t.setText(words);t.setTextColor(color);t.setTextSize(sp);
        return t;
    }

    private void showBoard(){
        switching=false;
        found=0;
        next.setVisibility(View.GONE);
        prompt.setTag(null);
        clue.setVisibility(View.VISIBLE);
        sample.setVisibility(View.VISIBLE);
        if(guest!=null){
            int index=(a.companions.selected()+scene+round)%4;
            guest.guest(index);
            guest.setTag("colour-guest-"+index);
        }
        stage.setText("Поле "+(round+1)+" из 5");
        updateCount();
        for(int i=0;i<5;i++)progress[i].setBackground(a.shape(i<=round?0xff7b8959:0xffdedec6,5,0));
        GradientDrawable swatch=a.shape(ColoringPage.COLORS[round],14,0x66433728);
        sample.setBackground(swatch);
        String words="Найди "+TASKS[scene][round];
        prompt.setText(words);
        field.removeAllViews();
        page=new ColoringPage(a,scene,round,this::select);
        field.addView(page,new FrameLayout.LayoutParams(-1,-2,Gravity.CENTER_HORIZONTAL));
        if(a.hasWindowFocus())a.say(round==4 ? words.replace("1 белую","одну белую").replace("1 белый","один белый") : words);
    }

    private void updateCount(){
        remaining.setText("Найдено "+found+" из "+GOALS[round]);
    }

    void hint(){
        if(switching || ended || total==15)return;
        for(int i=0;i<ColoringPage.COUNT;i++){
            if(page.color(i)==round && !page.marked(i)){page.hint(i);break;}
        }
    }

    private void select(int i){
        if(ended || switching || !page.isShown() || page.bee(i) || page.color(i)!=round || page.marked(i))return;
        page.mark(i);
        found++;
        total++;
        if(a.soundEnabled() && chime.play())tones++;
        updateCount();
        if(found<GOALS[round])return;
        switching=true;
        sample.setVisibility(View.GONE);
        clue.setVisibility(View.GONE);
        if(round==4){
            String words="Все 15 фигур найдены! "+a.praise.found();
            prompt.setText(words);
            prompt.setTag("success");
            remaining.setText("Найдено 15 из 15");
            a.goalReached(words,1200);
            return;
        }
        // Keep the marks and the praise until the next colour is explicitly requested.
        prompt.setText(CHEERS[round]);
        prompt.setTag("round-praise");
        next.setVisibility(View.VISIBLE);
        ((android.widget.ScrollView)a.box.getParent()).smoothScrollTo(0,0);
        int completed=round;
        a.later(850,()->{if(!ended && switching && round==completed)a.say(CHEERS[completed]);});
    }
}
