package ru.tihoryadom;

import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;

/** Summer meadow. All fifteen large silhouettes are painted and registered together. */
final class MeadowPage {
    private static final int INK = 0xff493626;
    private static final int STEM = 0xff61704a;
    private final Paint brush = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final Canvas c;
    private final ColoringPage page;

    private MeadowPage(Canvas canvas, ColoringPage colors) {
        c = canvas;
        page = colors;
        brush.setStrokeJoin(Paint.Join.ROUND);
        brush.setStrokeCap(Paint.Cap.ROUND);
    }

    static void draw(Canvas c, ColoringPage p) {
        c.save();
        c.clipRect(0,0,360,390);
        new MeadowPage(c,p).paint();
        c.restore();
    }

    private void paint() {
        landscape();
        sun(53,48);
        kite(300,47);
        cloud(165,46);
        butterfly(5,42,124,-13);
        butterfly(6,129,111,12);
        butterfly(7,220,131,-9);
        butterfly(8,315,122,15);
        tree(9,65,205);
        tree(10,177,221);
        tree(11,295,202);
        poppy(0,36,311,-12);
        poppy(1,107,340,9);
        poppy(2,179,318,-4);
        poppy(3,250,337,13);
        poppy(4,323,307,-7);
    }

    private void move(float x,float y) {
        path.rewind();
        path.moveTo(x,y);
    }

    private void color(int tint) {
        brush.setColor(tint);
        brush.setStyle(Paint.Style.FILL);
    }

    private void stroke(int tint,float weight) {
        brush.setStyle(Paint.Style.STROKE);
        brush.setStrokeWidth(weight);
        brush.setColor(tint);
        c.drawPath(path,brush);
    }

    private void paintShape(int tint,int edge,float weight) {
        path.close();
        color(tint);
        c.drawPath(path,brush);
        stroke(edge,weight);
    }

    private void object(int tint) {
        paintShape(tint,INK,2.4f);
    }

    private void curve(float x,float y,float a,float b,float u,float v,int tint,float width) {
        move(x,y);
        path.quadTo(a,b,u,v);
        stroke(tint,width);
    }

    private void dot(float x,float y,float radius,int tint) {
        color(tint);
        c.drawCircle(x,y,radius,brush);
    }

    private void landscape() {
        color(0xffefd7c0);
        brush.setShader(new LinearGradient(0,0,0,219,0xffc7dad9,0xfff7dfb9,Shader.TileMode.CLAMP));
        c.drawRect(0,0,360,390,brush);
        brush.setShader(null);

        // A little lane runs behind the trees through three rolling fields.
        move(-5,182);
        path.cubicTo(64,144,106,175,161,188);
        path.cubicTo(246,209,272,136,365,169);
        path.lineTo(365,398);path.lineTo(-5,398);
        paintShape(0xffc2bdab,0xff978c79,1.7f);
        move(-4,201);
        path.cubicTo(72,239,124,165,208,186);
        path.quadTo(288,213,364,182);
        path.lineTo(364,398);path.lineTo(-4,398);
        paintShape(0xffc3c393,0xff908760,1.8f);
        move(-4,229);
        path.cubicTo(131,199,177,263,266,233);
        path.quadTo(319,213,364,225);
        path.lineTo(364,398);path.lineTo(-4,398);
        paintShape(0xffa5b18a,0xff747f59,1.8f);
        move(236,241);
        path.cubicTo(212,264,114,254,114,302);
        path.lineTo(53,301);
        path.cubicTo(92,248,203,262,229,242);
        paintShape(0xffe6c997,0xffa89871,1.3f);
        move(-3,277);
        path.cubicTo(76,258,127,300,215,282);
        path.quadTo(301,263,364,278);
        path.lineTo(364,398);path.lineTo(-3,398);
        paintShape(0xffcfcc97,0xff889062,1.9f);
        for (int j=0;j<20;j++) {
            int x=4+(j*97)%352, y=292+(j*41)%100;
            curve(x-6,y-5,x-3,y-6,x,y,0xff9d9e68,1.6f);
            curve(x,y,x+2,y-8,x+6,y-9,0xff9d9e68,1.6f);
        }
    }

    private void sun(float x,float y) {
        page.target(12,x,y,37,37);
        c.save();
        c.translate(x,y);
        for (int i=0;i<12;i++) {
            move(0,-29);path.lineTo(0,i%2==0?-36:-33);
            stroke(INK,2.5f);
            c.rotate(30);
        }
        dot(0,0,24,page.fill(12));
        brush.setStyle(Paint.Style.STROKE);
        brush.setStrokeWidth(2.4f);brush.setColor(INK);
        c.drawCircle(0,0,24,brush);
        curve(-13,-3,-10,-8,-7,-3,INK,1.9f);
        curve(7,-3,10,-8,13,-3,INK,1.9f);
        curve(-7,7,0,14,7,7,INK,1.9f);
        c.restore();
    }

    private void cloud(float x,float y) {
        page.target(14,x,y,39,26);
        c.save();c.translate(x,y);
        move(-23,19);
        path.cubicTo(-41,19,-42,-6,-26,-8);
        path.cubicTo(-21,-26,-1,-30,10,-15);
        path.cubicTo(24,-20,32,-10,30,-3);
        path.cubicTo(44,4,36,22,22,20);
        path.quadTo(9,28,-5,20);
        path.quadTo(-15,24,-23,19);
        object(page.fill(14));
        curve(-26,-8,-21,-9,-18,-5,INK,1.65f);
        curve(10,-15,14,-10,13,-6,INK,1.65f);
        c.restore();
    }

    private void kite(float x,float y) {
        page.target(13,x,y,31,34);
        c.save();c.translate(x,y);
        move(-6,31);
        path.cubicTo(-13,56,-48,20,-68,41);
        stroke(0xff805943,1.9f);
        for (int i=0;i<2;i++) {
            c.save();c.translate(i==0?-21:-52,i==0?40:34);
            c.rotate(i==0?11:-12);
            move(-6,-5);path.lineTo(6,5);path.lineTo(6,-5);path.lineTo(-6,5);
            paintShape(0xffdc9f7d,0xff805943,1.5f);
            c.restore();
        }
        move(7,-31);path.lineTo(29,-5);path.lineTo(-6,31);path.lineTo(-28,-15);
        object(page.fill(13));
        curve(-28,-15,2,-15,29,-5,INK,1.7f);
        curve(7,-31,6,-3,-6,31,INK,1.7f);
        c.restore();
    }

    private void butterfly(int index,float x,float y,float angle) {
        page.target(index,x,y,34,29);
        int tint=page.fill(index);
        c.save();c.translate(x,y);c.rotate(angle);
        for (int sign=-1;sign<=1;sign+=2) {
            c.save();c.scale(sign,1);
            curve(1,-10,2,-18,8,-20,INK,1.7f);
            dot(8,-20,1.6f,INK);
            move(2,-6);
            path.cubicTo(11,-22,31,-27,29,-11);
            path.cubicTo(28,-3,26,0,19,3);
            path.cubicTo(32,9,23,24,14,19);
            path.quadTo(6,18,2,7);
            object(tint);
            curve(4,3,11,0,19,3,INK,1.8f);
            curve(10,-8,14,-14,21,-14,INK,1.8f);
            dot(15,10,1.75f,INK);
            c.restore();
        }
        move(0,-12);
        path.cubicTo(6,-12,4,13,0,14);
        path.cubicTo(-4,13,-6,-12,0,-12);
        paintShape(tint,INK,1.9f);
        c.restore();
    }

    private void tree(int index,float x,float y) {
        page.target(index,x,y,38,37);
        c.save();c.translate(x,y);
        int floor=index==10?51:62;
        color(0x3971774b);
        c.drawOval(-27,floor-3,26,floor+4,brush);
        move(-6,13);
        path.quadTo(-3,51,-11,floor);
        path.quadTo(1,floor+4,10,floor);
        path.quadTo(4,49,7,13);
        paintShape(0xffbd9063,0xff6e5038,2);
        curve(-2,37,-3,floor-12,-1,floor-6,0xff815838,1.5f);
        if (index==9) {
            move(-18,26);
            path.cubicTo(-35,29,-43,10,-31,1);
            path.cubicTo(-39,-11,-29,-24,-16,-23);
            path.cubicTo(-8,-39,15,-38,20,-21);
            path.cubicTo(36,-21,39,-6,31,3);
            path.cubicTo(42,19,29,30,17,26);
            path.quadTo(0,40,-18,26);
        } else if (index==10) {
            move(0,-35);
            path.quadTo(11,-18,23,-12);
            path.quadTo(21,-9,12,-9);
            path.quadTo(21,3,30,7);
            path.quadTo(30,11,18,11);
            path.quadTo(23,20,35,27);
            path.quadTo(0,39,-35,27);
            path.quadTo(-26,22,-18,11);
            path.quadTo(-31,11,-30,7);
            path.quadTo(-19,0,-12,-9);
            path.quadTo(-22,-9,-23,-12);
            path.quadTo(-14,-18,0,-35);
        } else {
            move(0,-35);
            path.cubicTo(10,-35,18,-28,18,-20);
            path.quadTo(32,-13,28,-2);
            path.cubicTo(45,15,28,34,6,32);
            path.cubicTo(-15,38,-42,25,-30,3);
            path.quadTo(-32,-12,-19,-17);
            path.quadTo(-17,-34,0,-35);
        }
        object(page.fill(index));
        if (index==10) {
            curve(-14,12,-7,14,-3,10,INK,1.8f);
            curve(3,-9,7,-6,12,-9,INK,1.8f);
        } else {
            curve(-21,-5,-19,-15,-11,-14,INK,1.8f);
            curve(19,12,16,19,10,18,INK,1.8f);
        }
        c.restore();
    }

    private void poppy(int index,float x,float y,float angle) {
        page.target(index,x,y,31,30);
        float lean=index%2==0?9:-9;
        float base=x+lean;
        curve(x,y+17,x-lean,356,base,395,0xff5b5034,4);
        curve(x,y+17,x-lean,356,base,395,STEM,1.9f);
        for (int side=-1;side<=1;side+=2) {
            int v=side==1?374:384;
            float u=x+(side==1?0:lean*.6f);
            move(u,v);
            path.quadTo(u+side*2,v-15,u+side*24,v-17);
            path.quadTo(u+side*18,v+1,u,v);
            paintShape(0xff91a366,0xff535439,1.75f);
            curve(u,v,u+side*5,v-6,u+side*15,v-11,STEM,1.35f);
        }
        c.save();c.translate(x,y);c.rotate(angle);
        move(0,-22);
        path.cubicTo(9,-33,29,-22,23,-9);
        path.cubicTo(34,-3,31,15,16,17);
        path.cubicTo(13,31,-9,32,-15,18);
        path.cubicTo(-34,19,-32,-4,-23,-10);
        path.cubicTo(-25,-26,-10,-31,0,-22);
        object(page.fill(index));
        curve(0,-22,-4,-17,0,-11,INK,1.8f);
        curve(23,-9,15,-10,10,-5,INK,1.8f);
        curve(16,17,16,10,10,7,INK,1.8f);
        curve(-15,18,-8,15,-8,9,INK,1.8f);
        curve(-23,-10,-13,-10,-10,-5,INK,1.8f);
        for (int j=0;j<9;j++) {
            c.rotate(40);
            dot(0,-6,1.6f,INK);
        }
        c.restore();
    }
}
