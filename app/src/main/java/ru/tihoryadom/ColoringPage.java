package ru.tihoryadom;

import android.graphics.*;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Random;
import java.util.function.IntConsumer;

/** Square targets include the margins of each shape for forgiving taps. */
final class ColoringPage extends ViewGroup {
    static final int SIDE=5, COUNT=SIDE*SIDE;
    static final int[] COLORS={0xffe9746c,0xfff6cf60,0xfff29bc8,0xff79b88a,0xfffffef9,0xff7faed8};
    static final String[] NAMES={"Красный","Жёлтый","Розовый","Зелёный","Белый","Синий"};
    private final int[] colors;
    private final boolean[] bees=new boolean[COUNT];
    private final Bitmap illustration;
    private final Paint brush=new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final RectF area=new RectF();
    private int hint=-1;

    // Avoid adjacent targets and use distinct distractors. Red and pink never coexist.
    static int[] layoutFor(int target,Random random) {
        ArrayList<Integer> positions=new ArrayList<>(COUNT);
        for(int i=0;i<COUNT;i++)positions.add(i);
        Collections.shuffle(positions,random);
        int[] grid=new int[COUNT], uses=new int[COLORS.length];
        java.util.Arrays.fill(grid,-1);
        int left=Coloring.GOALS[target];
        for(int i:positions){
            if((i%SIDE>0 && grid[i-1]==target) || (i%SIDE<SIDE-1 && grid[i+1]==target)
                || (i>=SIDE && grid[i-SIDE]==target) || (i+SIDE<COUNT && grid[i+SIDE]==target))continue;
            grid[i]=target;
            if(--left==0)break;
        }
        int other=target==2?0:2;
        for(int i=0;i<COUNT;i++){
            if(grid[i]!=-1)continue;
            int first=random.nextInt(COLORS.length),best=-1;
            for(int j=0;j<COLORS.length;j++){
                int c=(j+first)%COLORS.length;
                if(c==target || c==other || (i%SIDE>0 && grid[i-1]==c) || (i>=SIDE && grid[i-SIDE]==c))continue;
                if(best<0 || uses[c]<uses[best])best=c;
            }
            grid[i]=best;
            uses[best]++;
        }
        return grid;
    }

    // A row has at most three targets since they never touch horizontally.
    // Replace one distractor per row, avoiding a vertical pair of bumblebees.
    private void placeBees(int target,Random random){
        int previous=-1;
        int[] available=new int[SIDE];
        for(int row=0;row<SIDE;row++){
            int count=0;
            for(int col=0;col<SIDE;col++){
                if(col!=previous && colors[row*SIDE+col]!=target)available[count++]=col;
            }
            previous=available[random.nextInt(count)];
            bees[row*SIDE+previous]=true;
        }
    }

    ColoringPage(MainActivity a,int scene,int target,IntConsumer select){
        super(a);
        setTag("color-board");
        setWillNotDraw(false);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        setSoundEffectsEnabled(false);
        Random random=new Random();
        colors=layoutFor(target,random);
        if(scene==1)placeBees(target,random);
        illustration=Motifs.render(scene,colors,bees,random);
        for(int i=0;i<COUNT;i++){
            int index=i;
            String position=", ряд "+(1+i/SIDE)+", место "+(1+i%SIDE);
            View item;
            if(bee(i)){
                // Consume taps like a miss, without a click action, selection or chime.
                item=new View(a){
                    @Override public boolean dispatchTouchEvent(android.view.MotionEvent event){return true;}
                };
                item.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
                item.setContentDescription("Шмель"+position+". Искать нужно только бантики.");
            }else{
                item=new View(a){
                    @Override public CharSequence getAccessibilityClassName(){return Button.class.getName();}
                };
                item.setFocusable(true);
                item.setContentDescription(NAMES[colors[i]]+" цвет"+position);
                item.setOnClickListener(v->select.accept(index));
                item.setOnFocusChangeListener((v,focused)->invalidate());
            }
            item.setSoundEffectsEnabled(false);
            addView(item,new LayoutParams(1,1));
        }
    }

    boolean bee(int i){return bees[i];}
    int color(int i){return colors[i];}
    boolean marked(int i){return getChildAt(i).isSelected();}
    void mark(int i){
        if(bee(i))return;
        hint=-1;
        View item=getChildAt(i);
        item.setEnabled(false);
        item.setSelected(true);
        item.setContentDescription(item.getContentDescription()+". Найдено");
        invalidate();
    }
    void hint(int i){
        if(bee(i))return;
        hint=i;
        getChildAt(i).announceForAccessibility(getChildAt(i).getContentDescription());
        invalidate();
    }

    @Override protected void onMeasure(int ws,int hs){
        int w=Math.min(((MainActivity)getContext()).dp(430),MeasureSpec.getSize(ws));
        w=resolveSize(w,hs);
        setMeasuredDimension(w,w);
        for(int i=0;i<COUNT;i++){
            int x=i%SIDE, y=i/SIDE;
            getChildAt(i).measure(MeasureSpec.makeMeasureSpec((x+1)*w/SIDE-x*w/SIDE,MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec((y+1)*w/SIDE-y*w/SIDE,MeasureSpec.EXACTLY));
        }
    }
    @Override protected void onLayout(boolean changed,int left,int top,int right,int bottom){
        for(int i=0;i<COUNT;i++){
            int x=i%SIDE,y=i/SIDE;
            getChildAt(i).layout(x*getWidth()/SIDE,y*getHeight()/SIDE,(x+1)*getWidth()/SIDE,(y+1)*getHeight()/SIDE);
        }
    }
    @Override protected void onDraw(Canvas c){
        area.set(0,0,getWidth(),getHeight());
        brush.setStyle(Paint.Style.FILL);brush.setColor(Color.WHITE);
        c.drawBitmap(illustration,null,area,brush);
        c.save();
        c.scale(getWidth()/400f,getHeight()/400f);
        brush.setStrokeCap(Paint.Cap.ROUND);
        for(int i=0;i<COUNT;i++){
            float x=i%SIDE*80+40,y=i/SIDE*80+40;
            if(marked(i)){
                brush.setStyle(Paint.Style.FILL);
                brush.setColor(0xfffcf8ed); c.drawCircle(x,y,16,brush);
                brush.setColor(0xff395b41); c.drawCircle(x,y,14,brush);
                brush.setStrokeWidth(3.2f);brush.setColor(0xffffffff);
                c.drawLine(x-6,y,x-1,y+5,brush); c.drawLine(x-1,y+5,x+7,y-5,brush);
            }else if(hint==i || getChildAt(i).isFocused()){
                area.set(x-36,y-36,x+36,y+36);
                brush.setStyle(Paint.Style.STROKE);
                brush.setStrokeWidth(6);brush.setColor(0xfffff6db);c.drawRoundRect(area,18,18,brush);
                brush.setStrokeWidth(3);brush.setColor(0xff34503a);c.drawRoundRect(area,18,18,brush);
            }
        }
        c.restore();
    }
}
