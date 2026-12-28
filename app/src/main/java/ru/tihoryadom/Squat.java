package ru.tihoryadom;

import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;

/** A five-second, right-facing shallow squat, drawn in 320 x 210 design units. */
final class Squat {
    private static final float SHIN = 37, THIGH = 39, BACK = 43;
    private static final int LINE = 0xff51452e, WARM = 0xff987040;
    private static final Squat ART = new Squat();
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final Shader petals = new LinearGradient(-4,-26,5,-12,
        new int[]{0xfffffff9,0xfffff8dd,0xffd9c99a},null,Shader.TileMode.CLAMP);
    private final Shader face = new RadialGradient(7,-7,22,
        new int[]{0xffffdf69,0xffffc850,0xffde8835},null,Shader.TileMode.CLAMP);
    private final Shader shirt = new LinearGradient(-18,0,15,0,
        new int[]{0xffbb7146,0xffe69b61,0xfff4b77a,0xfff7cb90},null,Shader.TileMode.CLAMP);
    private final Shader leggings = new LinearGradient(-10,0,10,0,
        new int[]{0xff59603d,0xff849051,0xff9ca768},null,Shader.TileMode.CLAMP);
    private final Shader sleeve = new LinearGradient(-8,0,8,0,
        new int[]{0xffbd7149,0xffefaa71,0xfffbc48b},null,Shader.TileMode.CLAMP);
    private Canvas c;

    private Squat() {
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
    }

    static synchronized void draw(Canvas c, float seconds) {
        ART.c = c;
        c.save();
        try {
            ART.pose((float)(.5 - .5 * Math.cos(seconds * Math.PI * 2 / 5)));
        } finally {
            c.restore();
            ART.c = null;
        }
    }

    static synchronized void jump(Canvas c, float seconds) {
        ART.c = c;
        c.save();
        try {
            c.translate(160,198);
            c.scale(.9f,.9f);
            ART.hop(Math.abs(seconds % 2f - 1f));
        } finally {
            c.restore();
            ART.c = null;
        }
    }

    private static float ease(float t) {
        t = Math.max(0, Math.min(1, t));
        return t*t*(3-2*t);
    }

    private void hop(float distance) {
        // Time either side of the apex. Match the launch and landing velocities
        // (150 units/s) to the parabola, with a soft compression on the floor.
        float air = Math.max(0,12 * (1 - distance*distance / (.16f*.16f)));
        float toe = 1 - ease((distance-.16f)/.12f);
        float lift;
        if (distance <= .16f) lift = 6 + air;
        else if (distance <= .36f) {
            float t = (distance-.16f) / .20f;
            lift = 6 - 15*t*(2-t);
        } else {
            lift = -9 * (1 - ease((distance-.36f)/.40f));
        }
        float hip = -86 - lift;
        float ankle = -10 - air - 6*toe;
        float bend = Math.max(0,76 - (ankle-hip));
        float knee = ankle - SHIN + bend*.36f;
        oval(0x2a766244,0,1,44-air*.5f,4);
        line(0x635e5b39,1.3f,-87,1,87,1);
        for (int s=-1; s<=1; s+=2) {
            c.save();
            c.scale(s,1);
            float kx = 14 + bend*.19f;
            line(LINE,15,kx,knee,16,ankle);
            line(0xff747f4c,11.5f,kx,knee,16,ankle);
            line(LINE,20,10,hip,kx,knee);
            line(0xff889555,16.5f,10,hip,kx,knee);
            line(0xffa4af70,2,14,hip+9,kx+4,knee-6);
            line(LINE,12,16,ankle-8,16,ankle);
            line(0xfff6e8ca,9,16,ankle-8,16,ankle);
            // Toe tips leave the ground together and meet it before the heels.
            oval(0xffdca16a,17,ankle+3+toe*2,10,6+toe*3);
            line(LINE,6,9,-3-air,26,-3-air);
            line(0xfff7e3bb,3,9,-3-air,26,-3-air);
            line(0xffffebc9,1.6f,14,ankle,20,ankle);
            line(0xffffebc9,1.6f,13,ankle+3,21,ankle+3);
            c.restore();
        }
        torso(0,hip,0);
        line(LINE,10,0,hip-43,0,hip-68);
        line(0xff99a660,7,0,hip-43,0,hip-68);
        head(0,hip-74,0,true);
        // Both hands rest on the opposite shoulders throughout the jump.
        c.translate(0,hip-BACK);
        for(int s=-1; s<=1; s+=2) {
            line(LINE,16,s*13,1,s*15,25);
            line(0xffd88e59,12.5f,s*13,1,s*15,25);
        }
        for(int s=-1; s<=1; s+=2) {
            c.save();
            c.scale(s,1);
            line(LINE,14,15,25,-7,7);
            line(s<0 ? 0xffce8651 : 0xffe9a365,10.5f,15,25,-7,7);
            line(0xfff6bf80,1.6f,14,20,0,9);
            c.translate(-6,8);
            c.rotate(-47);
            oval(0xffd6d08a,0,-8,6,8);
            line(0xff968c53,1.1f,-2,-13,-2,-9);
            line(0xff968c53,1.1f,1,-14,1,-10);
            line(LINE,7,-4,0,4,0);
            line(0xfff5c990,4,-4,0,4,0);
            c.restore();
        }
    }

    private static float sin(float deg) { return (float)Math.sin(Math.toRadians(deg)); }
    private static float cos(float deg) { return (float)Math.cos(Math.toRadians(deg)); }

    private void pose(float t) {
        // Absolute inclinations from vertical. The knee flexes by shin + thigh.
        float shin = 3 + 17*t;
        float thigh = 4 + 44*t;
        float lean = 3 + 25*t;
        float ankleX = 147, ankleY = 188;
        float kneeX = ankleX + SHIN*sin(shin), kneeY = ankleY - SHIN*cos(shin);
        float hipX = kneeX - THIGH*sin(thigh), hipY = kneeY - THIGH*cos(thigh);
        float shoulderX = hipX + BACK*sin(lean), shoulderY = hipY - BACK*cos(lean);

        oval(0x20726843,153,198,70,5);
        oval(0x29605236,152,198,43,3);
        line(0x635e5b39,1.3f,56,199,254,199);
        // Parallel feet in slight three-quarter projection, with no ankle translation.
        leg(ankleX+9,ankleY-3,kneeX+9,kneeY-3,hipX+9,hipY-3,shin,thigh,true);
        arm(shoulderX+8,shoulderY-2,t,true);
        leg(ankleX-8,ankleY,kneeX-8,kneeY,hipX-8,hipY,shin,thigh,false);
        torso(hipX,hipY,lean);
        float neckX = shoulderX + sin(lean)*8;
        float neckY = shoulderY - cos(lean)*8;
        float nod = 3 + 12*t;
        float headX = neckX + sin(nod)*23;
        float headY = neckY - cos(nod)*23;
        line(LINE,10,shoulderX,shoulderY,headX,headY);
        line(0xff99a660,7,shoulderX,shoulderY,headX,headY);
        head(headX,headY,nod-3,false);
        arm(shoulderX-7,shoulderY,t,false);
    }

    private void leg(float ax,float ay,float kx,float ky,float hx,float hy,
                     float shin,float thigh,boolean far) {
        int base = far ? 0xff62683e : 0xff89945a;
        c.save();
        c.translate(ax,ay);
        c.rotate(shin);
        path.rewind();
        path.moveTo(-5,1);
        path.cubicTo(-5,-11,-11,-21,-7,-SHIN);
        path.quadTo(0,-SHIN-10,8,-SHIN);
        path.lineTo(5,1);
        path.close();
        paintPath(base,far ? null : leggings,LINE,1.8f);
        line(LINE,12,0,-2,0,-8);
        line(far ? 0xffc7ba9b : 0xfff5e9c9,9,0,-2,0,-8);
        line(WARM,1.1f,-4,-7,4,-7);
        c.restore();

        c.save();
        c.translate(hx,hy);
        c.rotate(-thigh);
        path.rewind();
        path.moveTo(-11,0);
        path.cubicTo(-11,-17,13,-16,11,0);
        path.lineTo(8,THIGH);
        path.cubicTo(8,THIGH+11,-8,THIGH+11,-8,THIGH);
        path.quadTo(-12,16,-11,0);
        path.close();
        paintPath(base,far ? null : leggings,LINE,1.8f);
        if (!far) line(0x80e0e6a8,1.4f,6,9,4,THIGH-6);
        c.restore();
        oval(base,kx,ky+2,6.6f,6.2f);
        shoe(ax,ay,far);
    }

    private void shoe(float x,float y,boolean far) {
        c.save();
        c.translate(x,y);
        path.rewind();
        path.moveTo(-8,6);
        path.quadTo(-10,-5,-5,-4);
        path.quadTo(1,-1,6,-5);
        path.quadTo(11,0,16,0);
        path.quadTo(24,1,22,6);
        path.close();
        paintPath(far ? 0xffb88960 : 0xffdba16b,null,LINE,1.7f);
        fill(far ? 0xffc9b894 : 0xfff7e3bb);
        c.drawRoundRect(-9,5,23,10,2,2,p);
        pen(LINE,1.7f);
        c.drawRoundRect(-9,5,23,10,2,2,p);
        line(0xffffebc9,1.6f,5,1,8,-2);
        line(0xffffebc9,1.6f,9,2,12,0);
        c.restore();
    }

    private void torso(float x,float y,float tilt) {
        c.save();
        c.translate(x,y);
        c.rotate(tilt);
        path.rewind();
        path.moveTo(-18,3);
        path.cubicTo(-14,-10,-20,-34,-10,-46);
        path.quadTo(-1,-51,9,-45);
        path.cubicTo(17,-36,10,-16,16,1);
        path.quadTo(1,8,-18,3);
        path.close();
        paintPath(0xffefae72,shirt,LINE,2);
        path.rewind();
        path.moveTo(-16,-3);
        path.quadTo(0,2,14,-4);
        pen(0xff995d39,1.6f);
        c.drawPath(path,p);
        for (int i=-11;i<14;i+=4) line(0x85975c38,1,i,0,i+1,3);
        line(LINE,6,-6,-46,6,-46);
        line(0xffffd792,3,-6,-46,6,-46);
        for (int j=0;j<3;j++) oval(0xffffe4aa,10,-32+j*7,1.3f,1.3f);
        c.restore();
    }

    private void arm(float x,float y,float t,boolean far) {
        float upper = (far ? 17 : 5) + 77*t;
        float lower = upper + 13 - 5*t;
        float ex = x + 26*sin(upper), ey = y + 26*cos(upper);
        float wx = ex + 23*sin(lower), wy = ey + 23*cos(lower);
        int skin = far ? 0xffb1ac69 : 0xffd4ce86;
        c.save();
        c.translate(wx,wy);
        c.rotate(-lower);
        path.rewind();
        path.moveTo(-4,-1);
        path.cubicTo(-9,6,-4,14,2,12);
        path.quadTo(7,11,6,5);
        path.quadTo(12,1,5,0);
        path.close();
        paintPath(skin,null,LINE,1.7f);
        line(0xff95834c,1.1f,-2,8,2,9);
        c.restore();
        line(LINE,13,ex,ey,wx,wy);
        line(far ? 0xffbc784b : 0xffe89b63,9.5f,ex,ey,wx,wy);
        c.save();
        c.translate(x,y);
        c.rotate(-upper);
        path.rewind();
        path.moveTo(-8,0);
        path.cubicTo(-8,-11,9,-11,8,0);
        path.lineTo(6,26);
        path.cubicTo(6,34,-6,34,-6,26);
        path.close();
        paintPath(0xffbe764a,far ? null : sleeve,LINE,1.8f);
        c.restore();
        line(far ? 0xffbc784b : 0xffe89b63,8,ex,ey,wx,wy);
        c.save();
        c.translate(wx,wy);
        c.rotate(-lower);
        fill(0xfff9cd8d);
        c.drawRoundRect(-6,-5,6,1,2,2,p);
        pen(LINE,1.5f);
        c.drawRoundRect(-6,-5,6,1,2,2,p);
        c.restore();
    }

    private void head(float x,float y,float angle,boolean front) {
        c.save();
        c.translate(x,y);
        c.rotate(angle);
        // Two layers of rounded ivory petals and an amber centre facing right.
        for(int layer=0;layer<2;layer++){
            c.save();
            if(layer==0){ c.rotate(18); c.scale(.95f,.95f); }
            for(int i=0;i<10;i++){
                path.rewind();
                path.moveTo(-4,-12);
                path.cubicTo(-17,-34,13,-39,7,-19);
                path.quadTo(6,-13,1,-11);
                path.close();
                paintPath(0xffe0c999,layer==0 ? null : petals,0xff7c653f,1.5f);
                line(0x65b79860,1,-1,-16,-2,-23);
                c.rotate(36);
            }
            c.restore();
        }
        if (front) c.translate(-3,0);
        fill(0xffe6a438);
        p.setShader(face);
        c.drawOval(-15,-18,21,18,p);
        p.setShader(null);
        pen(0xff75532c,1.9f);
        c.drawOval(-15,-18,21,18,p);
        float mid = front ? 3 : 10.5f;
        for(int s=-1;s<=1;s+=2) {
            float eye = mid + s*(front ? 7 : 5.5f);
            oval(0x89e57a52,eye + 1.7f*s,5,2.7f,2);
            oval(LINE,eye,-2,1.9f,2.9f);
            oval(0xfffff8da,eye+.5f,-3,.75f,.8f);
        }
        path.rewind();
        path.moveTo(mid-4,6);
        path.quadTo(mid,11,mid+4,6);
        pen(LINE,1.7f);
        c.drawPath(path,p);
        oval(0x7afff9bb,-6,-9,3,1.7f);
        oval(0x7afff9bb,-10,-4,1.2f,1.3f);
        c.restore();
    }

    private void paintPath(int color,Shader shader,int border,float width) {
        fill(color);
        p.setShader(shader);
        c.drawPath(path,p);
        p.setShader(null);
        pen(border,width);
        c.drawPath(path,p);
    }

    private void fill(int color) {
        p.setColor(color);
        p.setStyle(Paint.Style.FILL);
    }

    private void pen(int color,float width) {
        p.setColor(color);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(width);
    }

    private void line(int color,float width,float x,float y,float x2,float y2) {
        pen(color,width);
        c.drawLine(x,y,x2,y2,p);
    }

    private void oval(int color,float x,float y,float rx,float ry) {
        fill(color);
        c.drawOval(x-rx,y-ry,x+rx,y+ry,p);
    }
}
