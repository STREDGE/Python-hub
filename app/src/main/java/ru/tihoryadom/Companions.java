package ru.tihoryadom;

import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.io.IOException;
import java.io.InputStream;

/** Only the stable choice is persisted. The artwork ships with the app. */
final class Companions {
    private static final String KEY = "companion.v1", NONE = "none";
    private static final String[] IDS = {"mint","ember","daisy","snail"};
    private static final String[] NAMES = {"Мята","Огонёк","Ромашка","Улитка"};
    private static final String[] ASSETS = {"mint-ember","daisy-snail"};
    private final MainActivity a;
    private final Bitmap[] sheets = new Bitmap[2];
    private int selected = -1;
    private boolean loaded;

    Companions(MainActivity a) { this.a = a; }

    /** Check just once at launch. Returning from help never reopens onboarding. */
    boolean firstVisit() {
        if (loaded) return false;
        loaded = true;
        String saved = a.read(KEY);
        for (int i=0; i<IDS.length; i++) if (IDS[i].equals(saved)) selected=i;
        return selected<0 && !NONE.equals(saved) && a.storageAvailable();
    }

    private void choose(int i, Runnable next) {
        selected=i;
        if (a.storageAvailable()) a.save(KEY, i<0 ? NONE : IDS[i]);
        next.run();
    }

    private Bitmap sheet(int index) {
        if (sheets[index]==null) {
            BitmapFactory.Options options=new BitmapFactory.Options();
            options.inSampleSize=2;
            try (InputStream source=a.getAssets().open("companions/"+ASSETS[index]+".png")) {
                sheets[index]=BitmapFactory.decodeStream(source,null,options);
            } catch (IOException ignored) {
                // All actions and the visible names still work if artwork is unavailable.
            }
        }
        return sheets[index];
    }

    /** A view onto one side of the original photograph. Never stretch the portrait. */
    private final class Portrait extends View {
        private final Bitmap image;
        private final Rect crop;
        private final Path mask=new Path();
        private final Paint brush=new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private final RectF target=new RectF();
        private final boolean close;
        private final int index;

        Portrait(int i,boolean close) {
            super(a);
            this.index=i;
            this.close=close;
            image=sheet(i/2);
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
            int half=image==null?384:image.getWidth()/2;
            int height=image==null?512:image.getHeight();
            int left=i%2==0?0:half;
            if(close) {
                // Face centres are different, especially for the snail.
                int[] x={353,1085,343,1036}, y={475,545,360,479};
                int[] radius={332,345,338,267};
                float unit=half/768f;
                crop=new Rect(Math.round((x[i]-radius[i])*unit),Math.round((y[i]-radius[i])*unit),
                              Math.round((x[i]+radius[i])*unit),Math.round((y[i]+radius[i])*unit));
            } else {
                crop=new Rect(left+3,Math.round(height*.035f),left+half-5,Math.round(height*.93f));
            }
        }

        @Override protected void onMeasure(int ws,int hs){
            int w=MeasureSpec.getSize(ws);
            int h=close?w:Math.round((float)w*crop.height()/crop.width());
            setMeasuredDimension(w,resolveSize(h,hs));
        }

        @Override protected void onDraw(Canvas c) {
            target.set(0,0,getWidth(),getHeight());
            mask.rewind();
            float radius=close?getWidth()*.5f:a.dp(16);
            mask.addRoundRect(target,radius,radius,Path.Direction.CW);
            c.save();
            c.clipPath(mask);
            if(image!=null)c.drawBitmap(image,crop,target,brush);
            else{
                c.drawColor(QuietActivity.PALE);
                brush.setColor(QuietActivity.MOSS);
                brush.setTextAlign(Paint.Align.CENTER);
                brush.setTextSize(getWidth()*.4f);
                c.drawText(NAMES[index].substring(0,1),getWidth()/2f,getHeight()*.64f,brush);
            }
            c.restore();
            if(close){
                brush.setStyle(Paint.Style.STROKE);
                brush.setStrokeWidth(a.dp(2));
                brush.setColor(0xfffefaf0);
                c.drawCircle(getWidth()*.5f,getHeight()*.5f,getWidth()*.5f-a.dp(1),brush);
                brush.setStyle(Paint.Style.FILL);
            }
        }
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
        card.addView(new Portrait(index,false),-1,-2);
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
            :"Коснись портрета, чтобы выбрать того, кто тебе сейчас ближе.");
        if(first)a.button("Мне сейчас нехорошо",()->choose(-1,a::choose));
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
        if(selected>=0) {
            LinearLayout photo=new LinearLayout(a);
            photo.setOrientation(LinearLayout.VERTICAL);
            photo.setGravity(Gravity.CENTER);
            photo.setFocusable(true);
            photo.setTag("home-"+IDS[selected]);
            photo.setContentDescription(NAMES[selected]+". Сменить персонажа");
            photo.setOnClickListener(v->picker(false,a::home));
            photo.addView(new Portrait(selected,true),a.dp(88),a.dp(88));
            TextView name=label(NAMES[selected],15);
            name.setTypeface(Typeface.SERIF,Typeface.ITALIC);
            name.setTextColor(0xff464d2e);
            photo.addView(name,-1,-2);
            row.addView(photo,a.dp(96),-2);
        }
        a.add(row,-2);
    }

    void praise(String words) {
        if(selected<0){a.heading(words).setTag("praise");return;}
        LinearLayout row=new LinearLayout(a);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackground(a.shape(QuietActivity.PAPER,22,0xffffffff));
        row.setPadding(a.dp(10),a.dp(11),a.dp(12),a.dp(11));
        Portrait face=new Portrait(selected,true);
        face.setTag("praise-"+IDS[selected]);
        row.addView(face,a.dp(64),a.dp(64));
        TextView phrase=label(words,20);
        phrase.setTag("praise");
        phrase.setPadding(a.dp(12),0,0,0);
        phrase.setGravity(Gravity.START);
        phrase.setTypeface(Typeface.SERIF,Typeface.ITALIC);
        row.addView(phrase,stretch());
        a.add(row,-2);
    }
}
