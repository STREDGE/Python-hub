package ru.tihoryadom;

import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Short visual labels only. The full practice name still identifies each journal entry. */
final class PracticeMenu {
    private static final int SAGE=0, PEACH=1, LAKE=2, HONEY=3, ROSE=4, LILAC=5;
    private static final int[] PAPER={0xffdde8cd,0xfff6d8bc,0xffd4e5e6,0xfff5e4b7,0xfff0d7d1,0xffe6ddeb};
    private static final int[] INK={0xff385535,0xff7c4027,0xff285668,0xff715020,0xff803f47,0xff624460};

    static void open(MainActivity a,int best) {
        a.page("",a::home);
        a.box.setTag("practice-grid");
        a.box.setPadding(a.dp(14),0,a.dp(14),a.dp(18));
        heading(a,"Что сейчас ближе?",27,0xff374b30,4);
        if(best>=0){
            Button again=a.soft("Раньше помогало · "+MainActivity.NAMES[best]+"  ›",()->a.before(best));
            again.setTag("recommended");
            again.setTextSize(15);
            again.setTextColor(INK[SAGE]);
            again.setMinHeight(a.dp(48));
            again.setPadding(a.dp(10),a.dp(6),a.dp(10),a.dp(6));
            again.setBackground(paper(a, SAGE));
        }

        Tiles body = group(a,"Дыхание и тело",INK[SAGE]);
        body.tile(0,"Дыхание",R.drawable.tile_breathe,SAGE);
        body.tile(3,"Отдых мышц",R.drawable.tile_relax,PEACH);
        body.tile(4,"Движение",R.drawable.tile_move,LAKE);

        Tiles focus = group(a,"Переключить внимание",0xff70422c);
        focus.tile(5,"Найди цвет",R.drawable.tile_color,HONEY);
        focus.tile(6,"Найди меня",R.drawable.tile_find,LAKE);
        focus.tile(14,"Найди цифру",R.drawable.tile_digit,LILAC);
        focus.tile(7,"Щенок",R.drawable.tile_puppy,PEACH);
        focus.tile(8,"Зимний сад",R.drawable.tile_garden,SAGE);
        focus.tile(11,"Три в ряд",R.drawable.tile_match,ROSE);

        Tiles care = group(a,"Время для себя",0xff673d4c);
        care.tile(1,"5–4–3–2–1",R.drawable.tile_ground,LAKE);
        care.tile(2,"Ощущения",R.drawable.tile_feather,LILAC);
        care.tile(10,"Малый шаг",R.drawable.tile_steps,HONEY);
        care.tile(9,"Мои чувства",R.drawable.tile_feelings,ROSE);
        care.tile(12,"Что нужно?",R.drawable.tile_needs,SAGE);
        care.tile(13,"Чуть легче",R.drawable.tile_moment,PEACH);

        Button everyday=a.button("Не хочу делать упражнения",()->new Everyday(a).open());
        everyday.setMinHeight(a.dp(50));
    }

    private static void heading(MainActivity a,String title,int size,int ink,int top) {
        TextView t=new TextView(a);
        t.setText(title);
        t.setTextSize(size);
        t.setTextColor(ink);
        t.setTypeface(Typeface.SERIF,size>22?Typeface.NORMAL:Typeface.ITALIC);
        t.setShadowLayer(a.dp(3),0,0,0xfffff9e9);
        t.setIncludeFontPadding(false);
        if(Build.VERSION.SDK_INT>=28)t.setAccessibilityHeading(true);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);
        lp.setMargins(a.dp(3),a.dp(top),0,0);
        a.box.addView(t,lp);
    }

    private static Tiles group(MainActivity a,String title,int color) {
        heading(a,title,21,color,10);
        Tiles tiles=new Tiles(a);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);
        lp.topMargin=a.dp(6);
        a.box.addView(tiles,lp);
        return tiles;
    }

    private static RippleDrawable paper(MainActivity a,int tint) {
        return new RippleDrawable(ColorStateList.valueOf(0x44667441),
            a.shape(PAPER[tint],18,0x245d4932),null);
    }

    // Measure real translated labels at the user's font scale, including split-screen changes.
    static final class Tiles extends ViewGroup {
        private final MainActivity a;
        private final int gap;
        private int columns, width, height;

        Tiles(MainActivity a) {
            super(a);
            this.a=a;
            gap=a.dp(7);
        }

        void tile(int id,String name,int picture,int tint) {
            Button b=new Button(a);
            b.setTag("practice-"+MainActivity.IDS[id]);
            b.setAllCaps(false);
            b.setText(name);
            b.setTextSize(14);
            b.setTextColor(INK[tint]);
            b.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
            b.setLetterSpacing(0);
            b.setIncludeFontPadding(false);
            b.setGravity(Gravity.CENTER);
            b.setMinWidth(0);
            b.setMinimumWidth(0);
            b.setSingleLine(false);
            b.setContentDescription(name+". "+MainActivity.NAMES[id]+". "+MainActivity.DETAILS[id]);
            b.setStateListAnimator(null);
            b.setBackground(paper(a,tint));
            b.setPadding(a.dp(3),a.dp(7),a.dp(3),a.dp(7));
            Drawable icon=a.getDrawable(picture);
            icon.setBounds(0,0,a.dp(46),a.dp(46));
            b.setCompoundDrawables(null,icon,null,null);
            b.setCompoundDrawablePadding(a.dp(3));
            b.setOnClickListener(v->a.before(id));
            addView(b,new LayoutParams(-2,-2));
        }

        @Override protected void onMeasure(int ws,int hs) {
            int w=MeasureSpec.getSize(ws);
            int min=Math.max(a.dp(89), Math.round(((Button)getChildAt(0)).getTextSize()*5.9f));
            for(int i=0;i<getChildCount();i++){
                Button b=(Button)getChildAt(i);
                for(String part:b.getText().toString().split(" "))
                    min=Math.max(min,(int)Math.ceil(b.getPaint().measureText(part))+a.dp(8));
            }
            columns=Math.max(1,Math.min(3,(w+gap)/(min+gap)));
            width=Math.max(1,(w-gap*(columns-1))/columns);
            int cell=MeasureSpec.makeMeasureSpec(width,MeasureSpec.EXACTLY);
            height=Math.min(a.dp(96),Math.max(a.dp(86),Math.round(width*.83f)));
            for(int i=0;i<getChildCount();i++){
                View b=getChildAt(i);
                b.measure(cell,MeasureSpec.makeMeasureSpec(0,MeasureSpec.UNSPECIFIED));
                height=Math.max(height,b.getMeasuredHeight());
            }
            for(int i=0;i<getChildCount();i++)
                getChildAt(i).measure(cell,MeasureSpec.makeMeasureSpec(height,MeasureSpec.EXACTLY));
            int rows=(getChildCount()+columns-1)/columns;
            setMeasuredDimension(w,resolveSize(rows*(height+gap)-gap,hs));
        }

        @Override protected void onLayout(boolean changed,int l,int t,int r,int b) {
            for(int i=0;i<getChildCount();i++){
                int x=(i%columns)*(width+gap), y=(i/columns)*(height+gap);
                getChildAt(i).layout(x,y,x+width,y+height);
            }
        }
    }
}
