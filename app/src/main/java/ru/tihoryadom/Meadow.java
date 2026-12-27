package ru.tihoryadom;

import android.content.Context;
import android.graphics.*;
import android.view.View;
import java.util.Random;

/** Two layers of hand-drawn foliage, painted once per size. */
final class Meadow extends View {
    private final boolean landscape;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    Meadow(Context c, boolean hero) {
        super(c);
        landscape = hero;
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        setLayerType(LAYER_TYPE_SOFTWARE, null);
    }

    private void leaf(Canvas c,float x,float y,float angle,float length,int color) {
        c.save(); c.translate(x,y); c.rotate(angle);
        p.setColor(color);
        path.reset(); path.moveTo(0,0);
        path.cubicTo(length*.29f,-length*.28f,length*.58f,-length*.20f,length,0);
        path.cubicTo(length*.6f,length*.11f,length*.32f,length*.32f,0,0);
        c.drawPath(path,p);
        p.setStrokeWidth(length*.022f); p.setColor(0x55fcf8de);
        c.drawLine(1,0,length*.85f,0,p); c.restore();
    }

    private void sprig(Canvas c,float x,float y,float dx,float height,int color,boolean flower) {
        p.setColor(color); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(flower?1.2f:1.75f);
        path.reset(); path.moveTo(x,y); path.quadTo(x,y-height*.6f,x+dx,y-height);
        c.drawPath(path,p); p.setStyle(Paint.Style.FILL);
        for(int i=1;i<=5;i++){
            float t=i*.16f;
            leaf(c,x+dx*t*t,y-height*(1.2f*t-.2f*t*t),i%2==0?-140:-43,height*(.31f-.16f*t),color);
        }
        if(!flower)return;
        c.save(); c.translate(x+dx,y-height); c.rotate(dx);
        for(int i=0;i<8;i++){
            p.setColor(i%2==0?0xfffff8dd:0xfffffef4);
            c.drawOval(-2.7f,-10.5f,2.7f,-1,p); c.rotate(45);
        }
        p.setColor(0xffbf8539);c.drawCircle(0,0,3.7f,p);
        p.setColor(0xffe6b753);c.drawCircle(-.7f,-.5f,2.5f,p);c.restore();
    }

    @Override protected void onDraw(Canvas c) {
        int w=getWidth(), h=getHeight();
        if(w==0||h==0)return;
        if(!landscape){
            p.setShader(new LinearGradient(0,0,w,h,new int[]{0xfff0e5d1,0xfffcf8ef,0xffe8ebd9},null,Shader.TileMode.CLAMP));
            c.drawPaint(p);p.setShader(null);
            float s=w/390f;
            c.save(); c.scale(s,s);
            p.setMaskFilter(new BlurMaskFilter(10, BlurMaskFilter.Blur.NORMAL));
            for(int i=0;i<8;i++) leaf(c,402,52+i*33,148+i%3*13,110+i*8,0x1d716d3f);
            p.setMaskFilter(null);
            c.save(); c.translate(405,175); c.rotate(-47);
            sprig(c,0,0,-15,201,0x745a6730,false);
            c.restore(); c.restore();
            return;
        }
        c.save(); c.scale(w/340f,h/152f);
        path.reset();path.addRoundRect(0,0,340,152,26,26,Path.Direction.CW);c.clipPath(path);
        p.setShader(new LinearGradient(0,0,0,152,0xffe2e8cf,0xfff9e3b9,Shader.TileMode.CLAMP));c.drawPaint(p);p.setShader(null);
        p.setColor(0xfffff6d8);c.drawCircle(219,50,30,p);
        int[] hills = {0xffcccf9c,0xffb7bf8b,0xff91a376,0xff687f55};
        for(int i=0;i<4;i++){
            p.setColor(hills[i]);path.reset();path.moveTo(0,160);
            path.lineTo(0,66+i*19);path.cubicTo(95,18+i*19,150,144-i*9,340,58+i*26);
            path.lineTo(340,160);path.close();c.drawPath(path,p);
        }
        Random random = new Random(11);
        for(int i=0;i<130;i++){
            p.setColor(i%2==0?0x88fff6c1:0x6792a353);c.drawCircle(random.nextFloat()*340,98+random.nextFloat()*54,.6f+random.nextFloat(),p);
        }
        for(int i=0;i<12;i++){
            boolean left=i<6;
            sprig(c,left?9+i*16:340-(i-6)*14,169,random.nextInt(50)-25,43+random.nextInt(74),
                    i%2==0?0xff475f40:0xff61743f,i%3!=0);
        }
        for(int i=0;i<2400;i++){
            p.setColor(i%2==0?0x1affffe8:0x10403018);
            c.drawCircle(random.nextFloat()*340,random.nextFloat()*152,.55f,p);
        }
        c.restore();
    }
}
