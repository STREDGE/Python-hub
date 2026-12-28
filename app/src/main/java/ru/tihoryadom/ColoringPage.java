package ru.tihoryadom;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.widget.Button;
import java.util.function.IntConsumer;

/** The drawing and the accessible touch targets use a shared 360 by 390 canvas. */
final class ColoringPage extends ViewGroup {
    static final int[] COLORS={0xffed8079,0xff82ade4,0xff88c591,0xffffe28b,0xfffffef9};
    static final String[] NAMES={"Красный","Синий","Зелёный","Жёлтый","Белый"};
    static final int COUNT=15;
    private static final int WIDTH=360, HEIGHT=390, RES=3;
    private final Bitmap illustration;
    private final RectF[] bounds=new RectF[COUNT];
    private final Paint brush=new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Path clip=new Path();
    private final int slop;
    private float downX,downY;
    private boolean moved;
    private int hint=-1;

    static int group(int i) {
        return i<5 ? 0 : i<9 ? 1 : i<12 ? 2 : i<14 ? 3 : 4;
    }
    int fill(int i) {return COLORS[group(i)];}

    void target(int i,float x,float y,float rx,float ry) {
        bounds[i]=new RectF(x-rx,y-ry,x+rx,y+ry);
    }

    ColoringPage(MainActivity a,int scene,IntConsumer select) {
        super(a);
        slop=ViewConfiguration.get(a).getScaledTouchSlop();
        setWillNotDraw(false);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        setSoundEffectsEnabled(false);
        illustration=Bitmap.createBitmap(WIDTH*RES,HEIGHT*RES,Bitmap.Config.ARGB_8888);
        Canvas canvas=new Canvas(illustration);
        canvas.scale(RES,RES);
        switch(scene){
            case 0 -> MeadowPage.draw(canvas,this);
            case 1 -> SeaPages.draw(canvas,this,0);
            case 2 -> PlayPages.draw(canvas,this,0);
            case 3 -> SeaPages.draw(canvas,this,1);
            case 4 -> PlayPages.draw(canvas,this,1);
            default -> throw new IllegalArgumentException("Invalid drawing");
        }
        for(int i=0;i<COUNT;i++){
            int object=i;
            RectF b=bounds[i];
            View item=new View(a){
                @Override public CharSequence getAccessibilityClassName(){return Button.class.getName();}
            };
            item.setSoundEffectsEnabled(false);
            item.setFocusable(true);
            String location=(b.centerY()<130?"вверху":b.centerY()<260?"посередине":"внизу")
                +(b.centerX()<120?" слева":b.centerX()<240?" по центру":" справа");
            item.setContentDescription(NAMES[group(i)]+" цвет, "+location);
            item.setOnClickListener(v->select.accept(object));
            item.setOnFocusChangeListener((v,focused)->invalidate());
            addView(item,new LayoutParams(1,1));
        }
    }

    void mark(int i){
        hint=-1;
        View item=getChildAt(i);
        item.setEnabled(false);
        item.setSelected(true);
        item.setContentDescription(item.getContentDescription()+". Найдено");
        invalidate();
    }
    void hint(int i){hint=i;invalidate();}

    @Override protected void onMeasure(int ws,int hs){
        int w=MeasureSpec.getSize(ws);
        int h=resolveSize(Math.round(w*(float)HEIGHT/WIDTH),hs);
        setMeasuredDimension(w,h);
        for(int i=0;i<COUNT;i++){
            RectF b=bounds[i];
            getChildAt(i).measure(MeasureSpec.makeMeasureSpec(Math.round(b.width()*w/WIDTH),MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(Math.round(b.height()*h/HEIGHT),MeasureSpec.EXACTLY));
        }
    }

    @Override protected void onLayout(boolean changed,int left,int top,int right,int bottom){
        for(int i=0;i<COUNT;i++){
            RectF b=bounds[i];
            int x=Math.round(b.left*getWidth()/WIDTH), y=Math.round(b.top*getHeight()/HEIGHT);
            View item=getChildAt(i);
            item.layout(x,y,x+item.getMeasuredWidth(),y+item.getMeasuredHeight());
        }
    }

    @Override protected void onDraw(Canvas c){
        c.save();
        c.scale(getWidth()/(float)WIDTH,getHeight()/(float)HEIGHT);
        clip.rewind();
        clip.addRoundRect(0,0,WIDTH,HEIGHT,18,18,Path.Direction.CW);
        c.clipPath(clip);
        brush.setStyle(Paint.Style.FILL);
        brush.setColor(0xffffffff);
        c.drawBitmap(illustration,null,new RectF(0,0,WIDTH,HEIGHT),brush);
        for(int i=0;i<COUNT;i++){
            RectF b=bounds[i];
            float x=b.centerX(),y=b.centerY();
            if(getChildAt(i).isSelected()){
                brush.setStyle(Paint.Style.FILL);
                brush.setColor(0xffffffff);
                c.drawCircle(x,y,13,brush);
                brush.setColor(0xff244d37);
                c.drawCircle(x,y,11,brush);
                brush.setStrokeWidth(2.6f);
                brush.setStrokeCap(Paint.Cap.ROUND);
                brush.setColor(0xffffffff);
                c.drawLine(x-5,y,x-1,y+4,brush);
                c.drawLine(x-1,y+4,x+6,y-4,brush);
            }else if(hint==i || getChildAt(i).isFocused()){
                brush.setStyle(Paint.Style.STROKE);
                float radius=Math.min(b.width(),b.height())*.42f;
                brush.setStrokeWidth(6);brush.setColor(0xffffffff);c.drawCircle(x,y,radius,brush);
                brush.setStrokeWidth(3);brush.setColor(0xff243f30);c.drawCircle(x,y,radius,brush);
            }
        }
        c.restore();
    }

    // Allow fingers to land near an outline. Where two boxes overlap prefer the painted area.
    private int pick(float x,float y){
        if(x<0 || y<0 || x>=WIDTH || y>=HEIGHT)return -1;
        int pixel=illustration.getPixel((int)(x*RES),(int)(y*RES));
        float distance=Float.MAX_VALUE;
        int best=-1;
        for(int i=0;i<COUNT;i++){
            RectF b=bounds[i];
            float dx=Math.abs(x-b.centerX()),dy=Math.abs(y-b.centerY());
            if(dx>b.width()/2+3 || dy>b.height()/2+3)continue;
            float score=dx*dx+dy*dy;
            if(pixel==fill(i))score-=10000;
            if(score<distance){best=i;distance=score;}
        }
        return best;
    }

    @Override public boolean onInterceptTouchEvent(MotionEvent e){return true;}

    @Override public boolean onTouchEvent(MotionEvent event){
        float x=event.getX(), y=event.getY();
        switch(event.getActionMasked()){
            case MotionEvent.ACTION_DOWN -> {downX=x;downY=y;moved=false;}
            case MotionEvent.ACTION_POINTER_DOWN, MotionEvent.ACTION_CANCEL -> moved=true;
            case MotionEvent.ACTION_MOVE -> {if(Math.hypot(x-downX,y-downY)>slop)moved=true;}
            case MotionEvent.ACTION_UP -> {
                if(!moved && Math.hypot(x-downX,y-downY)<=slop){
                    int i=pick(x*WIDTH/getWidth(),y*HEIGHT/getHeight());
                    if(i>=0 && getChildAt(i).isEnabled())getChildAt(i).performClick();
                }
            }
        }
        return true;
    }
}
