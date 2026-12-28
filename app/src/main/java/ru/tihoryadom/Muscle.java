package ru.tihoryadom;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;

/** Six seated movements inside the exercise clock, in 320 by 210 units. */
final class Muscle {
    private static final Muscle ART = new Muscle();
    private static final int INK = 0xff534735, IVORY = 0xfffff2d4;
    private static final int[] TOP = {0xff90bbae, 0xffa4b9d1, 0xffdd9b9d, 0xffb6a5ca};
    private static final int[] HAND = {0xffc7d988, 0xffffbc74, 0xffffd66b, 0xffe6bc89};
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private Canvas c;
    private int zone, friend, accent;
    private float effort, breath, pulse;

    private Muscle() {
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
    }

    static synchronized void draw(Canvas c, int zone, boolean tense, float seconds) {
        int saved = c.save();
        try {
            c.translate(160, 0);
            ART.c = c;
            ART.pose(zone, tense, Math.max(0, seconds));
        } finally {
            ART.c = null;
            c.restoreToCount(saved);
        }
    }

    private void pose(int index, boolean tense, float seconds) {
        zone = index;
        friend = Math.floorMod(index, 4);
        accent = tense ? 0xffde6b23 : 0xff36825a;
        // A single gentle contraction, then a slower release. The hold lasts four seconds.
        float t = Math.min(1, seconds / (tense ? 1.25f : 1.75f));
        float ease = t*t*(3-2*t);
        effort = tense ? ease : 1-ease;
        float clock = tense ? seconds : 4+seconds;
        breath = (float)Math.sin(clock*Math.PI/2);
        pulse = .5f + .5f*(float)Math.sin(clock*Math.PI);

        oval(0xfff1edd9, 0,105,95,95);
        oval(0xfffaf5e3, 0,99,81,81);
        oval(0x247f663d, 0,188,42,5);
        seat();
        for (int side=-1; side<=1; side+=2) {
            c.save();
            c.scale(side, 1);
            leg();
            c.restore();
        }
        float lift = zone == 1 ? 7*effort : 0;
        float shoulder = 78 - lift - breath;
        jumper(shoulder);
        for (int side=-1; side<=1; side+=2) {
            c.save();
            c.scale(side, 1);
            arm(shoulder);
            c.restore();
        }
        head(clock);
    }

    private void seat() {
        for (int s=-1; s<=1; s+=2) {
            line(INK, 10, s*31,147,s*36,184);
            line(0xffb98756, 7, s*31,147,s*36,184);
            line(0xffffd198, 1.3f, s*30,155,s*33,177);
        }
        fill(0xffc59762);
        c.drawRoundRect(-49,138,49,152,6,6,p);
        edge(INK,1.6f);
        c.drawRoundRect(-49,138,49,152,6,6,p);
        fill(0xffe5b773);
        c.drawRoundRect(-52,126,52,145,9,9,p);
        edge(INK,1.7f);
        c.drawRoundRect(-52,126,52,145,9,9,p);
        line(0xffffd894,2,-44,131,44,131);
        line(0xffb98547,1.2f,-49,139,49,139);
    }

    // The thighs project toward the viewer. Feet stay supported as the knees firm up.
    private void leg() {
        float firm = zone==4 ? effort : 0;
        float knee = 17 + 2*firm, y = 138 - 2*firm;
        line(INK,20,knee,y,18,173);
        line(0xff65765b,16.5f,knee,y,18,173);
        line(0xff91a27e,2,knee+5,y+5,23,163);
        line(INK,16,18,169,18,180);
        line(IVORY,12.5f,18,169,18,180);
        line(0xffb97e5c,2,12,170,24,170);

        float curl = zone==5 ? effort : 0;
        float tip = 27-4*curl;
        path.rewind();
        path.moveTo(11,175);
        path.quadTo(16,177,24,174);
        path.cubicTo(tip+9,178,tip+6,186,tip,187);
        path.lineTo(15,187);
        path.quadTo(8,187,11,175);
        path.close();
        shape(IVORY);
        oval(zone==5 ? accent : TOP[friend],tip,182+curl,5,4-curl);
        arc(0xff92674d,1.2f,tip-5,178+curl,tip-2,180+curl,tip-4,184);
        if (zone==5) halo(20,180,16,10);

        path.rewind();
        path.moveTo(1,114);
        path.quadTo(14,106,22,114);
        path.lineTo(knee+10,y-2);
        path.cubicTo(knee+11,y+12,knee-9,y+13,knee-11,y+1);
        path.lineTo(1,124);
        path.close();
        shape(0xff82956b);
        arc(0xffa6b887,2.4f,knee-6,y-2,knee,y-8,knee+5,y-3);
        if (zone==4) halo(knee-1,y-6,13+firm,16);
    }

    private void jumper(float shoulder) {
        float waist = 22 + 1.2f*breath - (zone==3 ? 3.6f*effort : 0);
        line(INK,16,0,57,0,78);
        line(HAND[friend],12,0,57,0,78);
        path.rewind();
        path.moveTo(0,118);
        path.quadTo(-10,118,-23,116);
        path.cubicTo(-waist,104,-waist,91,-23,shoulder+3);
        path.quadTo(-24,shoulder-7,-9,70);
        path.quadTo(0,77,9,70);
        path.quadTo(24,shoulder-7,23,shoulder+3);
        path.cubicTo(waist,91,waist,104,23,116);
        path.quadTo(10,118,0,118);
        path.close();
        shape(TOP[friend]);
        arc(INK,6,-9,71,0,80,9,71);
        arc(IVORY,3.3f,-9,71,0,80,9,71);
        arc(0x88534735,1.5f,-20,111,0,115,20,111);
        for(int x=-18;x<=18;x+=4) line(0x60534735,1,x,114,x,116);
        // Embroidered three-leaf sprig.
        line(INK,1.2f,8,90,11,82);
        oval(IVORY,7,84,2.7f,1.7f);
        oval(IVORY,12,86,2.6f,1.6f);
        oval(IVORY,11,81,1.8f,2.6f);
        if(zone==3) {
            float radius = waist-6;
            halo(0,101,radius,10+breath);
            arc(accent,2,-radius*.6f,101,0,105+breath,radius*.6f,101);
        }
    }

    private void arm(float shoulder) {
        float upper = zone==0 ? .50f : .31f;
        float lower = zone==0 ? 1.61f : .42f;
        float ex = 21+23*(float)Math.sin(upper), ey = shoulder+23*(float)Math.cos(upper);
        float wx = ex+22*(float)Math.sin(lower), wy = ey+22*(float)Math.cos(lower);
        line(INK,17,20,shoulder,ex,ey);
        line(INK,15,ex,ey,wx,wy);
        line(TOP[friend],13.5f,20,shoulder,ex,ey);
        line(TOP[friend],11.5f,ex,ey,wx,wy);
        line(0x85fff9d6,1.9f,24,shoulder+1,ex+3,ey-2);
        if (zone==1) halo(22,shoulder,13,12);

        c.save();
        c.translate(wx,wy);
        c.rotate(-(float)Math.toDegrees(lower));
        float fist = zone==0 ? effort : 0;
        float length = zone==0 ? 8-6*fist : 4;
        for(int pass=0; pass<2; pass++) {
            int color = pass==0 ? INK : HAND[friend];
            float rim = pass==0 ? 2.2f : 0;
            line(color,11+rim,0,0,0,6);
            line(color,3.6f+rim,4,3,9-4*fist,6+3*fist);
            for (int i=0; i<4; i++) {
                float x=(i-1.5f)*2.8f;
                line(color,2.9f+rim,x,6,x*(1.38f-.44f*fist),6+length-(i==0?1.5f:0));
            }
        }
        line(INK,6,-5,-1,5,-1);
        line(IVORY,3,-5,-1,5,-1);
        if(zone==0) halo(0,7,14,14);
        c.restore();
    }

    private void head(float clock) {
        float y = 42-breath + (zone==2 ? 2*effort : 0);
        c.save();
        c.translate(0,y);
        c.rotate(1.7f*breath);
        Squat.characterHead(c,friend,0,0,.94f,clock);
        if(zone==2) {
            halo(0,0,31,31);
            int crease = ((int)(200*effort)<<24) | 0x0083462e;
            arc(crease,1.3f,-6,-10,0,-12+4*effort,6,-10);
            arc(crease,1.2f,-4,-13,0,-15+3*effort,4,-13);
        }
        c.restore();
    }

    private void halo(float x,float y,float rx,float ry) {
        int rgb = accent & 0x00ffffff;
        edge(0x38000000 | rgb, 6 + 2*pulse);
        c.drawOval(x-rx,y-ry,x+rx,y+ry,p);
        oval(0x20000000 | rgb,x,y,rx,ry);
        edge(0xfffff7df,4.7f);
        c.drawOval(x-rx,y-ry,x+rx,y+ry,p);
        edge(accent,2.7f);
        c.drawOval(x-rx,y-ry,x+rx,y+ry,p);
    }

    private void arc(int ink,float width,float x,float y,float cx,float cy,float ex,float ey) {
        path.rewind();
        path.moveTo(x,y);
        path.quadTo(cx,cy,ex,ey);
        edge(ink,width);
        c.drawPath(path,p);
    }

    private void shape(int color) {
        fill(color);
        c.drawPath(path,p);
        edge(INK,1.8f);
        c.drawPath(path,p);
    }

    private void oval(int color,float x,float y,float rx,float ry) {
        fill(color);
        c.drawOval(x-rx,y-ry,x+rx,y+ry,p);
    }

    private void line(int color,float width,float x,float y,float ex,float ey) {
        edge(color,width);
        c.drawLine(x,y,ex,ey,p);
    }

    private void fill(int color) {
        p.setColor(color);
        p.setStyle(Paint.Style.FILL);
    }

    private void edge(int color,float width) {
        p.setColor(color);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(width);
    }
}
