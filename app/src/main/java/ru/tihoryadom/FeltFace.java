package ru.tihoryadom;

import android.graphics.*;

/** Three small felt inserts follow the animated head. Eyes, freckles, fur and silhouette
 * stay on the original sheet. The expression is local to the current exercise view. */
final class FeltFace {
    // Mouth, viewer's left brow, right brow, angle of the line between the eyes.
    private static final float[][] ANCHORS={
        {415,498,-21, 262,403,-39, 460,311,10, -24},
        {1073,615,12, 1008,457,-17, 1207,508,41, 12},
        {410,403,-23, 285,326,-52, 424,261,9, -24},
        {922,482,16, 886,344,-14, 1031,386,47, 16}
    };
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final Path thread=new Path();
    private final Bitmap[] inserts=new Bitmap[3];
    private final int kind;
    private final float[] anchor;

    FeltFace(Bitmap sheet,int kind){
        this.kind=kind;anchor=ANCHORS[kind];
        for(int i=0;i<3;i++)inserts[i]=seam(sheet,3*i,i==0?44:kind<2?57:47,i==0?21:kind<2?24:19);
        p.setStrokeCap(Paint.Cap.ROUND);
    }

    private int sample(Bitmap sheet,int a,float x,float y,double cs,double sn){
        return sheet.getPixel((int)((anchor[a]+x*cs-y*sn)*sheet.getWidth()/1536),
                (int)((anchor[a+1]+x*sn+y*cs)*sheet.getHeight()/1024));
    }
    private static int mix(int a,int b,float f){
        return Math.round(a+(b-a)*f);
    }
    // Carry neighbouring strands across the existing stitches. Feather the outer edge.
    private Bitmap seam(Bitmap sheet,int a,int w,int h){
        double rad=Math.toRadians(anchor[a+2]),cs=Math.cos(rad),sn=Math.sin(rad);
        Bitmap patch=Bitmap.createBitmap(2*w,2*h,Bitmap.Config.ARGB_8888);
        for(int x=-w;x<w;x++){
            int top=sample(sheet,a,x,-h,cs,sn),bottom=sample(sheet,a,x,h,cs,sn);
            for(int y=-h;y<h;y++){
                float edge=Math.max(Math.abs(x)/(float)w,Math.abs(y)/(float)h);
                int alpha=(int)(255*Math.min(1,(1-edge)*4));
                float amount=(h+y)/(2f*h);
                int grain=((x*109+y*37+x*y*7)&15)-7;
                int r=mix(Color.red(top),Color.red(bottom),amount);
                int g=mix(Color.green(top),Color.green(bottom),amount);
                int b=mix(Color.blue(top),Color.blue(bottom),amount);
                patch.setPixel(x+w,y+h,Color.argb(alpha,tint(r+grain),tint(g+grain),tint(b+grain)));
            }
        }
        return patch;
    }
    private static int tint(int v){return Math.max(0,Math.min(255,v));}

    private void stitch(Canvas c,float x,float y,float tilt,float size,float curve,float thick){
        c.save();c.translate(x,y);c.rotate(tilt);
        thread.rewind();thread.moveTo(-size,0);thread.quadTo(0,curve,size,0);
        p.setStyle(Paint.Style.STROKE);
        p.setColor(0x60843e18);p.setStrokeWidth(thick+5);c.drawPath(thread,p);
        p.setColor(0xff512d16);p.setStrokeWidth(thick);c.drawPath(thread,p);
        p.setColor(0x9aca7733);p.setStrokeWidth(thick*.24f);
        c.translate(-1,-thick*.19f);c.drawPath(thread,p);
        c.restore();
    }

    void draw(Canvas c,int emotion,float t){
        float sway=(float)Math.sin(t);
        c.save();
        if(kind==0)c.rotate(2.1f*sway,385,800);
        if(kind==2)c.rotate(4*sway,365,472);
        p.setColor(Color.WHITE);
        for(int i=0;i<3;i++){
            int base=3*i;
            c.save();c.translate(anchor[base],anchor[base+1]);c.rotate(anchor[base+2]);
            Bitmap piece=inserts[i];
            c.drawBitmap(piece,-piece.getWidth()*.5f,-piece.getHeight()*.5f,p);
            c.restore();
        }
        for(int i=0;i<2;i++){
            int s=i==0?-1:1,base=i*3+3;
            float slant=switch(emotion){
                case 0->-30;case 1->16;case 2->30;case 3->25;case 5->20;default->i==0?21:4;
            };
            float y=switch(emotion){
                case 0->23;case 3->-13+3*sway;case 6->i==0?-14:10;default->4;
            };
            float size=kind<2?36:28;
            stitch(c,anchor[base],anchor[base+1]+y,anchor[9]+s*slant,size,emotion==0?-3:emotion==3?-25:-11,kind<2?15:12);
        }
        c.translate(anchor[0],anchor[1]+3);c.rotate(anchor[9]);
        switch(emotion){
            case 0->stitch(c,0,9,3,33,-29,11);
            case 1->stitch(c,3,5,12,21,-4,8);
            case 2->stitch(c,0,11,0,28,-34,9);
            case 3->{
                float height=19+1.6f*sway;
                p.setStyle(Paint.Style.FILL);p.setColor(0xff703718);
                c.drawOval(-17,-height,17,height,p);
                p.setColor(0xff381e13);c.drawOval(-13,2-height,12,height-5,p);
                p.setColor(0xffc37250);c.drawOval(-9,height-10,9,height-3,p);
            }
            case 5->stitch(c,-5,9,-11,24,-19,8);
            default->stitch(c,0,1,-2,25,0,7);
        }
        c.restore();
    }
}
