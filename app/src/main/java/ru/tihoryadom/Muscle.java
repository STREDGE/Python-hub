package ru.tihoryadom;

import android.graphics.*;
import java.util.Random;

/** Six seated movements inside the exercise clock, in 320 by 210 units. */
final class Muscle {
    private static final Muscle ART = new Muscle();
    private static final int INK = 0xff534735, IVORY = 0xfffff2d4;
    private static final int[] TOP = {0xff729c8d, 0xff819eb2, 0xffc9897a, 0xffa08699};
    private static final int[] HAND = {0xff8a9b35, 0xfff9a94f, 0xffdfac55, 0xffbca365};
    private static final float[] CX = {365,1090,355,940}, CY = {333,399,344,358};
    private static final float[] SCALE = {.105f,.097f,.091f,.133f};
    private static final Shader.TileMode CLAMP = Shader.TileMode.CLAMP;

    private static Shader band(float l,float t,float r,float b,int... colors) {
        return new LinearGradient(l,t,r,b,colors,null,CLAMP);
    }

    private static Shader soft(float x,float y,float radius,int... colors) {
        return new RadialGradient(x,y,radius,colors,null,CLAMP);
    }

    private static int tone(int base,int other,float weight) {
        return Color.rgb((int)(Color.red(base)*(1-weight)+Color.red(other)*weight),
                (int)(Color.green(base)*(1-weight)+Color.green(other)*weight),
                (int)(Color.blue(base)*(1-weight)+Color.blue(other)*weight));
    }

    // One fibre tile and a small set of yarn colours for all six poses.
    private static Shader texture() {
        Bitmap tile=Bitmap.createBitmap(128,128,Bitmap.Config.ARGB_8888);
        Canvas out=new Canvas(tile);
        Paint thread=new Paint(Paint.ANTI_ALIAS_FLAG);
        thread.setStrokeCap(Paint.Cap.ROUND);
        Random seed=new Random(64031);
        for(int i=0;i<2400;i++){
            float x=seed.nextFloat()*128,y=seed.nextFloat()*128;
            thread.setColor(seed.nextBoolean()?0x4efff6df:0x392a190e);
            thread.setStrokeWidth(.8f+seed.nextFloat()*1.5f);
            out.drawLine(x,y,x+seed.nextFloat()*9-4.5f,y+seed.nextFloat()*7-3.5f,thread);
        }
        BitmapShader result=new BitmapShader(tile,Shader.TileMode.MIRROR,Shader.TileMode.MIRROR);
        Matrix scale=new Matrix();
        scale.setScale(.32f,.32f);
        result.setLocalMatrix(scale);
        return result;
    }

    private static final Shader FUZZ=texture();
    private static final Shader KNEE=soft(15,131,19,0xffacb78a,0xff819069,0xff556143,0xff3f4736);
    private static final Shader LEG=band(8,0,28,0,0xff445338,0xff85986c,0xff7c9065,0xff485c3e);
    private static final Shader SOCK=band(0,174,0,187,0xffcbb596,0xfffff5df,0xffefddbc,0xffb29570);
    private static final Shader PAD=band(0,126,0,145,0xffac733d,0xfff1ce8a,0xffd49c55,0xff976036);
    private static final Shader TIMBER=band(0,141,0,152,0xff60412b,0xffc38a54,0xff8e5831);
    private static final Shader SHADE=soft(0,0,1,0x9049321b,0x50483420,0x00483420);

    private static final class Outfit {
        final Shader knit,sleeve,palm,neck;
        Outfit(int i){
            int dye=TOP[i],lit=tone(dye,IVORY,.46f),dark=tone(dye,0xff30211a,.52f);
            int skin=HAND[i],light=tone(skin,IVORY,.43f),low=tone(skin,0xff341e0d,.55f);
            knit=soft(-6,88,36,lit,dye,dye,dark);
            sleeve=band(-1,0,1,0,dark,lit,dye,dark);
            palm=soft(-2,6,11,light,skin,low);
            neck=band(-7,0,7,0,low,skin,light,low);
        }
    }
    private static final Outfit[] CLOTHES={new Outfit(0),new Outfit(1),new Outfit(2),new Outfit(3)};
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private Canvas c;
    private int zone, friend, accent;
    private float effort, breath, pulse;

    private Muscle() {
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
    }

    static void draw(Canvas c, int zone, boolean tense, float seconds) {
        draw(c,null,zone,tense,seconds);
    }

    static synchronized void draw(Canvas c, MainActivity a, int zone, boolean tense, float seconds) {
        int saved = c.save();
        try {
            c.translate(160, 0);
            ART.c = c;
            ART.pose(a, zone, tense, Math.max(0, seconds));
        } finally {
            ART.c = null;
            c.restoreToCount(saved);
        }
    }

    private void pose(MainActivity a, int index, boolean tense, float seconds) {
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
        shadow(0,186,52,7);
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
        head(a==null?null:a.art.get(friend),clock);
    }

    private void seat() {
        for (int s=-1; s<=1; s+=2) {
            line(INK, 10, s*31,147,s*36,184);
            line(0xffb98756, 7, s*31,147,s*36,184);
            line(0xffffd198, 1.3f, s*30,155,s*33,177);
        }
        path.rewind();path.addRoundRect(-49,138,49,152,6,6,Path.Direction.CW);
        cloth(TIMBER,0);
        path.rewind();path.addRoundRect(-52,126,52,145,9,9,Path.Direction.CW);
        cloth(PAD,0);
        for(int x=-46;x<47;x+=5){
            line(0x83533721,1.5f,x,140,x+2,138);
            line(0xfff9dcaa,.9f,x,139,x+2,137);
        }
        shadow(0,134,42,11);
    }

    // The thighs project toward the viewer. Feet stay supported as the knees firm up.
    private void leg() {
        float firm = zone==4 ? effort : 0;
        float knee = 17 + 2*firm, y = 138 - 2*firm;
        shadow(20,186,17,4);
        yarn(LEG,19,knee,y,18,173);
        yarn(SOCK,14,18,169,18,180);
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
        cloth(SOCK,0);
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
        cloth(KNEE,0);
        arc(0xffa6b887,2.4f,knee-6,y-2,knee,y-8,knee+5,y-3);
        if (zone==4) halo(knee-1,y-6,13+firm,16);
    }

    private void jumper(float shoulder) {
        float waist = 22 + 1.2f*breath - (zone==3 ? 3.6f*effort : 0);
        yarn(CLOTHES[friend].neck,14,0,57,0,78);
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
        cloth(CLOTHES[friend].knit,0);
        // Rows of fine V stitches follow the changing width of the sweater.
        for(int row=0;row<7;row++){
            float y=81+4.5f*row;
            for(int col=-4;col<=4;col++){
                float x=col*(waist-4)/4;
                line(0x43fff4c9,1,x-1,y,x,y+1.6f);
                line(0x30533521,.9f,x,y+1.6f,x+1,y);
            }
        }
        shadow(0,71,16,6);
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
        sleeve(20,shoulder,ex,ey,7.8f);
        sleeve(ex,ey,wx,wy,6.8f);
        if (zone==1) halo(22,shoulder,13,12);

        c.save();
        c.translate(wx,wy);
        c.rotate(-(float)Math.toDegrees(lower));
        float fist = zone==0 ? effort : 0;
        float length = zone==0 ? 8-6*fist : 4;
        Shader palm=CLOTHES[friend].palm;
        yarn(palm,11.8f,0,0,0,6);
        for (int i=0; i<4; i++) {
            float x=(i-1.5f)*2.8f;
            float end=x*(1.38f-.44f*fist), y=6+length-(i==0?1.5f:0);
            line(0x95513c21,3.8f,x,6,end,y);
            yarn(palm,3.1f,x,6,end,y);
            line(0x88fff1bb,.8f,x-.5f,6,end-.5f,y-.5f);
        }
        yarn(palm,4,4,3,9-4*fist,6+3*fist);
        line(0x985e422a,5,-5,-1,5,-1);
        line(IVORY,3,-5,-1,5,-1);
        if(zone==0) halo(0,7,14,14);
        c.restore();
    }

    // The head is a cutout of the original felt sheet. The masks keep the
    // seated characters' old arms and shell out of the animated sweater.
    private boolean portrait(CompanionArt art,float clock) {
        if(art==null)return false;
        int saved=c.save();
        try {
            c.scale(SCALE[friend],SCALE[friend]);
            c.translate(-CX[friend],-CY[friend]);
            path.rewind();
            if(friend==0){
                float sway=2.1f*(float)Math.sin(clock);
                c.rotate(sway,385,800);
                path.moveTo(20,0);path.lineTo(720,0);path.lineTo(720,390);
                path.cubicTo(610,622,425,689,295,556);
                path.quadTo(211,485,20,510);path.close();
                c.clipPath(path);
                c.rotate(-sway,385,800);
            } else if(friend==1){
                path.moveTo(700,20);path.lineTo(1490,20);path.lineTo(1490,490);
                path.cubicTo(1330,635,1196,683,1081,682);
                path.cubicTo(964,681,875,651,700,501);path.close();
                c.clipPath(path);
            } else if(friend==3){
                path.moveTo(720,88);path.lineTo(1250,88);path.lineTo(1250,304);
                path.cubicTo(1060,302,1079,399,1075,453);
                path.cubicTo(1077,614,806,603,780,450);
                path.lineTo(720,450);path.close();
                c.clipPath(path);
            }
            return art.feltHead(c,clock);
        } finally {
            c.restoreToCount(saved);
        }
    }

    private void head(CompanionArt art,float clock) {
        float y = 42-breath + (zone==2 ? 2*effort : 0);
        c.save();
        c.translate(0,y);
        c.rotate(1.7f*breath);
        boolean photo=portrait(art,clock);
        if(!photo) Squat.characterHead(c,friend,0,0,.94f,clock);
        if(zone==2) {
            halo(0,0,31,31);
            int crease = ((int)(200*effort)<<24) | 0x0083462e;
            if(photo){
                c.save();c.translate(.3f,3.8f);c.rotate(-15);c.scale(.7f,.85f);
            }
            arc(crease,1.3f,-6,-10,0,-12+4*effort,6,-10);
            arc(crease,1.2f,-4,-13,0,-15+3*effort,4,-13);
            if(photo)c.restore();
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

    private void shadow(float x,float y,float rx,float ry) {
        c.save();c.translate(x,y);c.scale(rx,ry);
        fill(Color.WHITE);p.setShader(SHADE);c.drawCircle(0,0,1,p);
        p.setShader(null);c.restore();
    }

    private void cloth(Shader dye,float width) {
        if(width>0)edge(Color.WHITE,width);else fill(Color.WHITE);
        p.setShader(dye);c.drawPath(path,p);
        p.setShader(FUZZ);c.drawPath(path,p);
        p.setShader(null);
    }

    private void yarn(Shader dye,float width,float x,float y,float xx,float yy) {
        path.rewind();path.moveTo(x,y);path.lineTo(xx,yy);cloth(dye,width);
    }

    private void sleeve(float x,float y,float ex,float ey,float radius) {
        float length=(float)Math.hypot(ex-x,ey-y);
        c.save();c.translate(x,y);
        c.rotate(-(float)Math.toDegrees(Math.atan2(ex-x,ey-y)));
        c.save();c.scale(radius,radius);
        edge(Color.WHITE,2);
        p.setShader(CLOTHES[friend].sleeve);
        c.drawLine(0,0,0,length/radius,p);
        c.restore();
        edge(Color.WHITE,radius*2);p.setShader(FUZZ);
        c.drawLine(0,0,0,length,p);
        p.setShader(null);
        c.restore();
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
