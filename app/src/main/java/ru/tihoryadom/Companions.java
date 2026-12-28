package ru.tihoryadom;

import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.*;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Only the stable choice is persisted. The artwork ships with the app. */
final class Companions {
    private static final String KEY = "companion.v1", NONE = "none";
    private static final String[] IDS = {"mint","ember","daisy","snail"};
    private static final String[] NAMES = CompanionArt.NAMES;
    private final MainActivity a;
    private static final String[] POSITIONS={"Сверху слева","Сверху справа","Снизу слева","Снизу справа"};
    private boolean motion=true;
    private int corner=1;
    private LinearLayout greeting;
    int selected(){return selected;}
    boolean moving(){return motion;}
    CompanionArt current(){return selected<0?null:a.art.get(selected);}

    private int selected = -1;
    private boolean loaded;

    Companions(MainActivity a) { this.a = a; }

    /** Check just once at launch. Returning from help never reopens onboarding. */
    boolean firstVisit() {
        if (loaded) return false;
        loaded = true;
        motion=!"off".equals(a.read("companion.motion"));
        try{corner=Math.floorMod(Integer.parseInt(a.read("companion.corner")),4);}
        catch(NumberFormatException first){corner=1;}
        String saved = a.read(KEY);
        for (int i=0; i<IDS.length; i++) if (IDS[i].equals(saved)) selected=i;
        return selected<0 && !NONE.equals(saved) && a.storageAvailable();
    }

    private void choose(int i, Runnable next) {
        selected=i;
        if (a.storageAvailable()) a.save(KEY, i<0 ? NONE : IDS[i]);
        next.run();
    }

    private TextView label(String words,int size) {
        TextView t=new TextView(a);
        t.setText(words);
        t.setTextSize(size);
        t.setTextColor(QuietActivity.INK);
        t.setGravity(Gravity.CENTER);
        return t;
    }

    private LinearLayout.LayoutParams stretch() {
        return new LinearLayout.LayoutParams(0,-2,1);
    }

    void tabs(boolean picking) {
        LinearLayout row=new LinearLayout(a);
        row.setBackground(a.shape(0xdffff9ef,25,0xfffefdf6));
        row.setPadding(a.dp(3),a.dp(3),a.dp(3),a.dp(3));
        row.setBaselineAligned(false);
        for(int i=0;i<2;i++){
            boolean active=(i==1)==picking;
            TextView t=label(i==0?"Главная":"Кто рядом",16);
            t.setMinHeight(a.dp(48));
            t.setSelected(active);
            t.setFocusable(true);
            t.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
            if(active) {
                t.setTextColor(Color.WHITE);
                t.setBackground(a.shape(QuietActivity.MOSS,23,0));
            } else {
                t.setOnClickListener(v->{if(picking)a.home();else picker(false,a::home);});
            }
            row.addView(t,stretch());
        }
        a.add(row,-2);
    }

    private View card(int index) {
        boolean current=index==selected;
        LinearLayout card=new LinearLayout(a);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER);
        card.setPadding(a.dp(5),a.dp(5),a.dp(5),a.dp(5));
        GradientDrawable paper=a.shape(current?0xffe6ead1:0xfafffaf1,20,0xffffffff);
        if(current)paper.setStroke(a.dp(2),QuietActivity.MOSS);
        card.setBackground(new RippleDrawable(ColorStateList.valueOf(0x447c8140),paper,null));
        card.setTag("pick-"+IDS[index]);
        card.setContentDescription(NAMES[index]+(current?". Сейчас рядом":". Выбрать"));
        card.setFocusable(true);
        card.setSelected(current);
        card.setOnClickListener(v->choose(index,a::home));
        card.addView(new CompanionArt.Figure(a,index,false),-1,a.dp(129));
        TextView name=label((current?"✓  ":"")+NAMES[index],18);
        name.setTypeface(Typeface.SERIF);
        name.setMinHeight(a.dp(34));
        card.addView(name,-1,-2);
        return card;
    }

    void picker(boolean first,Runnable back){
        a.page("",first?null:back);
        if(!first)tabs(true);
        TextView title=a.label("Кто сегодня рядом?",30);
        title.setTypeface(Typeface.SERIF);
        title.setShadowLayer(a.dp(4),0,0,0xfffff8e9);
        if(android.os.Build.VERSION.SDK_INT>=28)title.setAccessibilityHeading(true);
        a.text(first?"Выбери того, кто тебе по душе. Позже можно передумать."
            :"Выбери, кто побудет рядом. На главной фигурку можно перетащить в другой угол.");
        if(first)a.button("Мне сейчас плохо",()->choose(-1,a::choose));
        for(int r=0;r<2;r++){
            LinearLayout row=new LinearLayout(a){
                @Override protected void onMeasure(int ws,int hs){
                    int w=Math.min(a.dp(306),MeasureSpec.getSize(ws));
                    super.onMeasure(MeasureSpec.makeMeasureSpec(w,MeasureSpec.EXACTLY),hs);
                }
            };
            row.setBaselineAligned(false);
            row.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams left=stretch(),right=stretch();
            left.rightMargin=a.dp(6);
            right.leftMargin=a.dp(6);
            row.addView(card(2*r),left);
            row.addView(card(2*r+1),right);
            a.add(row,-2);
            ((LinearLayout.LayoutParams)row.getLayoutParams()).gravity=Gravity.CENTER_HORIZONTAL;
        }
        a.soft(first?"Пропустить":"Без персонажа",()->choose(-1,a::home));
        if(!first){
            CheckBox animate=new CheckBox(a);
            animate.setText("Движения персонажа");
            animate.setTextColor(QuietActivity.INK);
            animate.setTextSize(17);
            animate.setMinHeight(a.dp(48));
            animate.setChecked(motion);
            animate.setOnCheckedChangeListener((v,on)->{
                motion=on;
                a.save("companion.motion",on?"on":"off");
            });
            a.add(animate,-2);
            Button position=a.soft("Место на главной · "+POSITIONS[corner],()->{});
            position.setOnClickListener(v->new android.app.AlertDialog.Builder(a)
                .setTitle("Где будет персонаж?")
                .setSingleChoiceItems(POSITIONS,corner,(dialog,which)->{
                    corner=which;a.save("companion.corner",""+corner);
                    position.setText("Место на главной · "+POSITIONS[corner]);
                    dialog.dismiss();
                }).show());
        }
    }

    void welcome(){
        tabs(false);
        LinearLayout row=new LinearLayout(a);
        row.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout words=new LinearLayout(a);
        words.setOrientation(LinearLayout.VERTICAL);
        TextView title=label("Как ты сейчас?",selected<0?35:30);
        title.setGravity(Gravity.START);
        title.setTypeface(Typeface.SERIF);
        title.setShadowLayer(a.dp(4),0,0,0xfffff4e3);
        TextView sub=label("Можно на минуту остановиться",18);
        sub.setGravity(Gravity.START);
        sub.setTypeface(Typeface.SERIF,Typeface.ITALIC);
        sub.setTextColor(0xff505639);
        sub.setPadding(0,a.dp(5),0,0);
        words.setPadding(0,a.dp(12),a.dp(5),a.dp(12));
        words.addView(title,-1,-2);
        words.addView(sub,-1,-2);
        row.addView(words,stretch());
        greeting=row;
        a.add(row,-2);
    }

    /** Dock next to a real layout sibling, so even long text never sits beneath the figure. */
    void place(Button space){
        if(selected<0)return;
        LinearLayout.LayoutParams lp=(LinearLayout.LayoutParams)space.getLayoutParams();
        a.box.removeView(space);
        LinearLayout bottom=new LinearLayout(a);
        bottom.setGravity(Gravity.CENTER_VERTICAL);
        bottom.addView(space,stretch());
        a.box.addView(bottom,lp);
        a.box.setClipChildren(false);
        greeting.setClipChildren(false);
        bottom.setClipChildren(false);
        CompanionArt.Figure friend=new CompanionArt.Figure(a,selected,motion);
        friend.setTag("home-"+IDS[selected]);
        friend.setFocusable(true);
        friend.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
        friend.setContentDescription(NAMES[selected]+". Сменить персонажа. Положение можно изменить во вкладке «Кто рядом».");
        friend.setOnClickListener(v->picker(false,a::home));
        Dock dock=new Dock(friend,greeting,bottom);
        friend.setOnTouchListener(dock);
        dock.attach(false);
    }

    private final class Dock implements View.OnTouchListener {
        private final View v;
        private final LinearLayout top,bottom;
        private final Rect visible=new Rect();
        private final int[] origin=new int[2];
        private float startX,startY;
        private boolean dragging;

        Dock(View v,LinearLayout top,LinearLayout bottom){this.v=v;this.top=top;this.bottom=bottom;}

        void attach(boolean reveal){
            if(v.getParent()!=null)((ViewGroup)v.getParent()).removeView(v);
            LinearLayout row=corner<2?top:bottom;
            row.addView(v,corner%2,new LinearLayout.LayoutParams(a.dp(112),a.dp(132)));
            if(reveal)v.post(()->v.requestRectangleOnScreen(new Rect(0,0,v.getWidth(),v.getHeight()),true));
        }

        public boolean onTouch(View view,MotionEvent event){
            float x=event.getRawX(), y=event.getRawY();
            View parent=(View)v.getParent();
            switch(event.getActionMasked()){
                case MotionEvent.ACTION_DOWN -> {
                    startX=x;startY=y;dragging=false;
                    v.getLocationOnScreen(origin);
                    Viewport.bounds(a.box,visible);
                    v.getParent().requestDisallowInterceptTouchEvent(true);
                }
                case MotionEvent.ACTION_MOVE -> {
                    if(!dragging && Math.hypot(x-startX,y-startY)>ViewConfiguration.get(a).getScaledTouchSlop()){
                        dragging=true;parent.setTranslationZ(a.dp(8));
                    }
                    if(dragging){
                        float left=Math.max(visible.left,Math.min(visible.right-v.getWidth(),origin[0]+x-startX));
                        float topEdge=Math.max(visible.top,Math.min(visible.bottom-v.getHeight(),origin[1]+y-startY));
                        v.setTranslationX(left-origin[0]);v.setTranslationY(topEdge-origin[1]);
                    }
                }
                case MotionEvent.ACTION_UP,MotionEvent.ACTION_CANCEL -> {
                    boolean release=event.getActionMasked()==MotionEvent.ACTION_UP;
                    v.getParent().requestDisallowInterceptTouchEvent(false);
                    v.setTranslationX(0);v.setTranslationY(0);parent.setTranslationZ(0);
                    if(release && dragging){
                        corner=(y>=visible.centerY()?2:0)+(x>=visible.centerX()?1:0);
                        a.save("companion.corner",""+corner);
                        v.post(()->{if(v.isAttachedToWindow())attach(true);});
                    }else if(release)v.performClick();
                    dragging=false;
                }
            }
            return true;
        }
    }

    private static final class Viewport {
        static void bounds(View content,Rect out){
            View scroll=(View)content.getParent();
            int[] xy=new int[2];scroll.getLocationOnScreen(xy);
            out.set(xy[0]+content.getPaddingLeft(),xy[1],xy[0]+scroll.getWidth()-content.getPaddingRight(),xy[1]+scroll.getHeight());
        }
    }

    void praise(String words, boolean showCompanion) {
        LinearLayout row=new LinearLayout(a);
        row.setGravity(Gravity.CENTER_VERTICAL);
        GradientDrawable garden=new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{0xffd5eacb,0xffedf5d9});
        garden.setCornerRadius(a.dp(24));
        garden.setStroke(a.dp(1),0xffb7d0ac);
        row.setBackground(garden);
        boolean portrait=showCompanion && selected>=0;
        row.setPadding(a.dp(portrait?10:21),a.dp(portrait?13:22),a.dp(18),a.dp(portrait?13:22));
        if(portrait){
            CompanionArt.Figure face=new CompanionArt.Figure(a,selected,motion);
            face.setTag("praise-"+IDS[selected]);
            row.addView(face,a.dp(80),a.dp(94));
        }
        TextView phrase=label(words,21);
        phrase.setTag("praise");
        phrase.setPadding(a.dp(portrait?10:0),0,0,0);
        phrase.setTextColor(0xff243f28);
        phrase.setLineSpacing(0,1.14f);
        phrase.setGravity(portrait?Gravity.START:Gravity.CENTER);
        phrase.setTypeface(Typeface.SERIF,Typeface.ITALIC);
        row.addView(phrase,stretch());
        a.add(row,-2);
    }
}
