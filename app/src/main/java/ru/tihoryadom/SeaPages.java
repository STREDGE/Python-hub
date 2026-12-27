package ru.tihoryadom;

import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;

/** Two hand-drawn scenes on the shared 360 by 390 page. */
final class SeaPages {
    private static final int INK = 0xff49352e, GLASS = 0xffb9afb2, LINEN = 0xffe6d4bb;
    private static final int SHADE = 0x403f2920, GLEAM = 0x85f8e6d5;
    private final Canvas c;
    private final ColoringPage page;
    private final Paint brush = new Paint(Paint.ANTI_ALIAS_FLAG);
    private int color;

    static void draw(Canvas c, ColoringPage p, int variant) {
        SeaPages scene = new SeaPages(c, p);
        if (variant == 0) scene.reef(); else scene.sky();
    }

    private SeaPages(Canvas canvas, ColoringPage page) {
        c = canvas;
        this.page = page;
        brush.setStrokeJoin(Paint.Join.ROUND);
        brush.setStrokeCap(Paint.Cap.ROUND);
    }

    private void begin(int id, int x, int y, int rx, int ry) {
        page.target(id, x, y, rx, ry);
        color = page.fill(id);
        c.save();
        c.translate(x, y);
    }

    private void end() { c.restore(); }

    private void fill(int tint) {
        brush.setStyle(Paint.Style.FILL);
        brush.setColor(tint);
    }

    private void pen(int tint, float width) {
        brush.setStyle(Paint.Style.STROKE);
        brush.setStrokeWidth(width);
        brush.setColor(tint);
    }

    private void backdrop(int top, int base) {
        fill(INK);
        brush.setShader(new LinearGradient(0,0,0,390,top,base,Shader.TileMode.CLAMP));
        c.drawRect(0,0,360,390,brush);
        brush.setShader(null);
    }

    private static final class Curve {
        final Path path = new Path();
        Curve(float x, float y) { path.moveTo(x,y); }
        Curve l(float x, float y) { path.lineTo(x,y); return this; }
        Curve q(float u, float v, float x, float y) { path.quadTo(u,v,x,y); return this; }
        Curve b(float u, float v, float s, float t, float x, float y) {
            path.cubicTo(u,v,s,t,x,y);
            return this;
        }
    }

    private Curve at(float x, float y) { return new Curve(x,y); }

    private void flat(int tint, Curve curve) {
        curve.path.close();
        fill(tint);
        c.drawPath(curve.path,brush);
    }

    private void shape(int tint, Curve curve) {
        flat(tint,curve);
        stroke(INK,2.4f,curve);
    }

    private void stroke(int tint, float width, Curve curve) {
        pen(tint,width);
        c.drawPath(curve.path,brush);
    }

    private void line(Curve curve) { stroke(INK,1.9f,curve); }

    private void spot(int tint, float x, float y, float rx, float ry) {
        fill(tint);
        c.drawOval(x-rx,y-ry,x+rx,y+ry,brush);
    }

    private void oval(int tint, float x, float y, float rx, float ry) {
        spot(tint,x,y,rx,ry);
        pen(INK,2.4f);
        c.drawOval(x-rx,y-ry,x+rx,y+ry,brush);
    }

    private void box(int tint, int l, int t, int r, int b, int radius) {
        fill(tint);
        c.drawRoundRect(l,t,r,b,radius,radius,brush);
        pen(INK,2.4f);
        c.drawRoundRect(l,t,r,b,radius,radius,brush);
    }

    private void face(int x, int y, int gap) {
        spot(INK,x-gap,y,1.9f,2.6f);
        spot(INK,x+gap,y,1.9f,2.6f);
        line(at(x-4,y+4).q(x,y+9,x+4,y+4));
    }

    private void star(int x, int y) {
        shape(color,at(0,-29).q(4,-29,10,-10).q(35,-11,28,-4).l(15,7)
            .q(25,34,14,25).l(0,16).q(-24,35,-19,21).l(-15,7)
            .q(-43,-12,-23,-10).l(-10,-10).q(-4,-29,0,-29));
        face(x,y,7);
    }

    private void fish(boolean tall) {
        shape(color,at(-15,0).q(-40,-34,-32,-4).q(-39,31,-15,6));
        if (tall) {
            shape(color,at(-19,-8).q(-4,-20,2,-31).q(17,-22,13,0)
                .q(22,18,0,30).q(0,16,-19,9));
        } else {
            shape(color,at(-13,-12).q(-13,-31,10,-16).l(7,-10));
        }
        oval(color,4,0,26,17);
        if (tall) {
            stroke(SHADE,5,at(-7,-12).q(0,0,-6,12));
            stroke(SHADE,5,at(4,-14).q(12,0,5,14));
        } else {
            shape(color,at(4,3).q(-18,-5,-11,8).q(-3,14,4,3));
        }
        spot(INK,17,-4,2.5f,3);
        line(at(22,4).q(24,7,28,5));
        stroke(GLEAM,3,at(-4,-10).q(1,-13,7,-12));
    }

    private void bubbles(int x, int y) {
        for (int i=0; i<3; i++) {
            float cx=x+(i%2)*8, cy=y-i*14, r=5-i;
            pen(0x89e4e6d4,1.4f);
            c.drawCircle(cx,cy,r,brush);
            spot(0x91e4e6d4,cx-1,cy-1,1,1);
        }
    }

    private void reef() {
        backdrop(0xffc7dfd7,0xff8ab6bc);
        flat(0x39f6edd8,at(67,0).l(119,0).l(37,267).l(0,222));
        flat(0x26f6edd8,at(148,0).l(175,0).l(125,244).l(61,275));
        stroke(0x80e9e9d8,5,at(0,10).q(25,18,60,10).q(90,2,130,10)
            .q(170,17,210,9).q(250,0,294,9).q(323,17,360,8));
        flat(0xff92aca8,at(0,260).q(24,240,40,292).q(120,259,173,295)
            .q(219,250,284,285).q(326,236,360,252).l(360,390).l(0,390));
        flat(0xffe4cba3,at(0,298).q(86,277,183,306).q(239,319,360,273).l(360,390).l(0,390));
        flat(0xffd5b68f,at(0,353).q(96,384,187,361).q(322,336,360,360).l(360,390).l(0,390));
        for (int i=0;i<36;i++) spot(0x507e5d47,10+(i*71)%341,317+(i*43)%68,2+i%4,1.6f);
        bubbles(79,106); bubbles(281,48); bubbles(103,201); bubbles(270,273); bubbles(170,121);

        begin(3,45,56,34,24);
        c.rotate(-9);
        fish(false);
        end();

        // Whale and twin water jets.
        begin(5,139,65,41,34);
        stroke(0xff7a999a,3,at(-11,-15).q(-13,-38,-25,-29));
        stroke(0xff7a999a,3,at(-11,-16).q(-6,-38,3,-32));
        shape(color,at(20,3).q(10,-22,30,-12).q(49,-27,34,-4).q(26,3,26,11));
        shape(color,at(-37,5).b(-37,-28,6,-23,14,-4).q(21,8,31,0)
            .q(26,30,-13,25).q(-37,23,-37,5));
        flat(0x66eddccb,at(-34,13).q(-10,22,18,13).q(-15,34,-34,13));
        shape(color,at(-2,9).q(13,10,8,22).q(-2,24,-2,9));
        spot(INK,-23,1,2.4f,3);
        line(at(-36,8).q(-29,13,-24,8));
        end();

        begin(9,229,50,37,29);
        c.rotate(-15);
        for (int sign : new int[]{-1,1}) {
            c.save(); c.scale(1,sign);
            shape(color,at(9,-9).q(25,-31,10,-26).q(-3,-23,-1,-10));
            shape(color,at(-15,-4).q(-36,-21,-31,-10).l(-20,0));
            c.restore();
        }
        oval(color,24,0,12,10);
        spot(INK,27,-3,2,2);
        line(at(29,3).q(32,5,35,3));
        oval(color,-5,0,22,16);
        line(at(-14,0).l(-10,-8).l(0,-8).l(5,0).l(0,8).l(-10,8).l(-14,0).l(-26,0));
        line(at(5,0).l(16,0));
        end();

        begin(13,315,77,34,32);
        c.scale(-1,1); fish(true);
        end();

        begin(11,44,154,33,32);
        for(int i=0;i<12;i++){
            c.rotate(30);
            shape(color,at(-5,-19).l(0,-30).l(5,-19));
        }
        oval(color,0,0,24,23);
        spot(SHADE,-11,-13,3,3); spot(SHADE,4,-16,4,3); spot(SHADE,15,12,3,3);
        face(0,-2,10);
        end();

        begin(12,151,154,46,34);
        box(color,-12,-30,-4,-12,3); box(color,-12,-33,3,-25,3);
        oval(GLASS,-39,-7,4,10); oval(GLASS,-39,8,4,10);
        box(color,-39,-5,-26,5,2);
        box(color,-19,16,19,26,5);
        box(color,-34,-17,40,22,19);
        for (int x : new int[]{-13,12}) {
            oval(GLASS,x,2,9,9);
            stroke(GLEAM,2,at(x-5,2).q(x-4,-3,x,-3));
        }
        end();

        begin(2,243,136,35,36);
        for (int i=-2; i<=2; i++) {
            int x=i*12;
            Curve leg=at(i*8,6).q(x,10,x,20).q(x+(i<0?-1:1)*2,26,x+(i<0?-1:1)*5,24);
            stroke(INK,12,leg); stroke(color,7.3f,leg);
        }
        oval(color,0,-8,24,23);
        stroke(GLEAM,3,at(-16,-17).q(-13,-23,-7,-24));
        face(0,-6,10);
        end();

        begin(7,56,246,30,40);
        shape(color,at(-12,-7).q(-38,-6,-21,17).l(-8,11));
        shape(color,at(11,-29).q(-13,-49,-20,-22).q(-26,-6,-9,-5)
            .b(-23,11,8,16,4,27).q(-1,35,-9,29).q(-14,21,-8,24)
            .q(-3,28,-4,21).q(-12,14,-17,25).q(-22,41,-2,38)
            .b(20,36,7,15,14,9).q(19,-1,6,-10).l(23,-10)
            .q(32,-13,26,-20).l(14,-21).q(13,-26,11,-29));
        spot(INK,3,-23,2.6f,3);
        line(at(1,1).l(11,3)); line(at(2,8).l(9,10));
        end();

        begin(1,143,242,31,31);
        c.rotate(-15); star(0,-3);
        end();

        begin(8,230,232,34,32);
        c.scale(-1,1); c.rotate(9); fish(true);
        end();

        begin(6,315,202,31,39);
        for (int i=-2; i<=2; i++) {
            int x = i*10;
            Curve arm = at(x,-3).b(x+8,12,x-7,17,x+1,32-Math.abs(i)*3);
            stroke(INK,6,arm); stroke(color,2.4f,arm);
        }
        shape(color,at(-29,1).b(-29,-47,29,-47,29,1)
            .q(22,12,14,2).q(7,11,0,2).q(-7,11,-14,2).q(-22,12,-29,1));
        face(0,-13,10);
        stroke(GLEAM,3,at(-19,-17).q(-15,-24,-10,-24));
        end();

        begin(10,44,332,27,36);
        shape(color,at(-4,30).b(-6,11,-32,7,-24,-16).q(-16,-10,-8,-2)
            .q(-15,-23,1,-34).q(13,-20,6,4).q(11,-12,24,-20)
            .b(33,8,8,11,6,30));
        line(at(1,24).l(0,-17));
        oval(0xffb4998a,1,30,20,6);
        end();

        begin(0,129,337,40,33);
        for (int s : new int[]{-1,1}) {
            c.save(); c.scale(s,1);
            for (int j=0;j<3;j++) line(at(14,3+j*5).l(29-j*4,5+j*7).l(33-j*4,12+j*7));
            shape(color,at(16,0).q(9,-20,18,-26).l(25,-17).l(30,-29)
                .q(46,-6,25,-5).l(21,5));
            c.restore();
        }
        oval(color,0,5,23,15);
        face(0,1,10);
        end();

        begin(14,221,332,23,23);
        shape(0xffc29e9d,at(-29,8).q(-46,-21,-26,-21).q(-24,-38,-9,-30)
            .q(2,-42,12,-29).q(25,-36,27,-19).q(43,-17,29,8));
        oval(color,0,0,21,21);
        stroke(0xffd3bea8,2.4f,at(7,15).q(14,11,15,4));
        shape(0xffd7aca5,at(-34,13).q(0,23,34,13).q(29,34,0,31).q(-30,34,-34,13));
        end();

        begin(4,311,320,31,29);
        c.rotate(16);
        shape(color,at(-11,24).q(-44,-6,-24,-14).q(-22,-29,-10,-22)
            .q(0,-32,10,-22).q(24,-29,24,-14).q(44,-6,11,24).q(0,29,-11,24));
        for (int x : new int[]{-21,-9,9,21}) line(at(x/3,18).q(x/2,2,x,x*x>100?-10:-18));
        end();
    }

    private void sky() {
        backdrop(0xff9f9cb9,0xffd5b8b2);
        // A faint arc of dust with pinpricks of light.
        stroke(0x24f0d7ca,45,at(-40,210).b(70,68,226,245,404,21));
        stroke(0x45ebcfc0,1.3f,at(3,148).b(125,69,235,199,359,54));
        for (int i=0;i<64;i++) {
            int x = 7+(i*137)%346, y = 8+(i*61)%285;
            spot(0xa6f1dbba,x,y,i%3+1,1.5f);
            if(i%7==0) stroke(0xbde9daca,1.8f,at(x,y-5).l(x,y+5));
        }
        flat(0xffc7b9ac,at(0,304).q(120,263,259,307).q(320,322,360,281)
            .l(360,390).l(0,390));
        flat(0xffbaa99f,at(0,341).q(108,383,235,358).q(293,344,360,351)
            .l(360,390).l(0,390));
        for (int x : new int[]{5,103,158,229,332}) {
            int y = 372 - x%23;
            spot(0xffa29591,x,y,17,5);
            spot(0xffd4bdab,x,y+2,14,4);
        }

        begin(12,48,50,37,37);
        for (int i=0;i<10;i++) {
            Curve ray = at(0,-29).l(0,-34);
            stroke(INK,6,ray);
            stroke(color,2.4f,ray);
            c.rotate(36);
        }
        oval(color,0,0,24,24);
        face(0,-1,10);
        stroke(GLEAM,3,at(-16,-11).q(-11,-17,-5,-17));
        end();

        begin(7,146,58,43,30);
        c.rotate(-19);
        oval(0xffceb3a6,0,0,42,10);
        oval(color,0,0,28,28);
        stroke(SHADE,4,at(-22,-12).q(-4,-6,19,-15));
        shape(0xffe0c3ac,at(-42,0).q(0,14,42,0).b(43,15,-42,15,-42,0));
        line(at(-14,17).q(-4,20,10,18));
        end();

        begin(1,234,44,38,31);
        c.rotate(21);
        box(color,-34,-10,34,10,3);
        for(int s : new int[]{-1,1}) {
            line(at(s*23,-9).l(s*23,9));
            line(at(s*12,0).l(s*34,0));
        }
        box(color,-12,-16,12,16,5);
        oval(GLASS,0,1,6,6);
        line(at(0,-17).l(0,-26));
        spot(INK,0,-26,3,3);
        end();

        begin(10,316,72,30,30);
        c.rotate(17);
        oval(color,0,0,28,28);
        stroke(SHADE,6,at(-20,-14).q(0,-7,19,-15));
        stroke(GLEAM,4,at(-23,4).q(-1,15,23,4));
        line(at(-15,18).q(6,23,15,16));
        end();

        begin(0,60,152,37,46);
        c.rotate(26);
        shape(0xffe2b595,at(-9,23).q(-11,34,0,45).q(14,32,8,23));
        for (int s : new int[]{-1,1}) {
            c.save(); c.scale(s,1);
            shape(color,at(7,14).q(30,-3,27,32).l(11,24));
            c.restore();
        }
        shape(color,at(-12,23).q(-26,-13,0,-44).q(26,-13,12,23));
        line(at(-11,-24).q(0,-19,11,-24));
        oval(LINEN,0,-4,10,10);
        oval(GLASS,0,-4,6,6);
        box(0xffbaa69c,-11,22,11,28,3);
        end();

        // A loose tether behind the floating astronaut.
        stroke(0xff9a8082,2,at(110,90).b(105,119,63,176,154,158));
        begin(14,151,154,37,43);
        c.rotate(-11);
        box(GLASS,-22,-8,17,24,5);
        for(int s : new int[]{-1,1}) {
            c.save(); c.scale(s,1);
            shape(color,at(2,17).l(14,15).l(19,31).q(29,43,8,37).l(2,27));
            shape(color,at(10,-6).q(20,-3,24,-15).b(33,-26,42,-7,25,4).l(12,11));
            line(at(23,-11).l(32,-6));
            line(at(7,30).l(18,27));
            c.restore();
        }
        box(color,-15,-9,15,23,7);
        box(GLASS,-8,4,8,14,3);
        line(at(-3,9).l(2,9));
        oval(color,0,-19,22,21);
        box(0xff665657,-17,-28,17,-8,9);
        stroke(GLEAM,3,at(-11,-19).q(-10,-23,-5,-23));
        end();

        begin(2,236,132,31,31);
        oval(color,0,0,29,29);
        spot(SHADE,-13,-10,9,7);
        spot(SHADE,13,-15,4,4);
        spot(SHADE,17,2,7,5);
        spot(SHADE,-4,15,6,5);
        stroke(GLEAM,2,at(-20,-12).q(-16,-19,-10,-15));
        end();

        begin(6,315,175,38,30);
        flat(0x38f5ddb7,at(-14,11).l(-29,55).l(33,55).l(14,11));
        c.rotate(-8);
        oval(color,0,8,24,13);
        oval(color,0,-5,20,21);
        face(0,-13,7);
        shape(color,at(-36,6).q(0,-15,36,6).q(13,22,-36,10));
        for(int x : new int[]{-19,0,19}) oval(LINEN,x,6,3,3);
        end();

        begin(5,43,246,33,33);
        oval(color,0,0,31,31);
        flat(0xffa7af8b,at(-27,-10).l(-17,-21).l(-5,-21).l(-3,-10).l(-12,-6)
            .l(-6,0).l(-16,3).l(-26,-3));
        flat(0xffa7af8b,at(-11,2).q(-6,-1,0,5).l(6,8).l(-7,25).l(-12,12));
        flat(0xffa7af8b,at(10,-24).l(21,-18).l(28,-6).l(17,-4)
            .l(14,4).l(3,0).l(8,-11).l(0,-15));
        stroke(GLEAM,3,at(13,16).q(20,12,21,6));
        end();

        begin(13,127,241,32,32);
        flat(0xffe1b5a2,at(-20,-4).q(-29,17,-66,36).q(-23,36,6,18));
        stroke(0xffefd7b3,3,at(-45,31).q(-18,20,-7,7));
        c.rotate(19); star(0,-3);
        end();

        begin(9,216,226,35,39);
        for(int s : new int[]{-1,1}) {
            c.save(); c.scale(s,1);
            line(at(9,-23).l(16,-34));
            oval(color,16,-34,4,4);
            shape(color,at(9,7).q(17,21,26,2).q(36,-2,31,12).q(26,25,11,21));
            oval(color,9,30,10,5);
            c.restore();
        }
        oval(color,0,16,15,15);
        oval(color,0,-9,26,19);
        face(0,-7,10);
        spot(INK,0,-17,2,3);
        end();

        begin(3,309,263,32,38);
        line(at(0,-21).l(0,-34));
        oval(color,0,-34,4,4);
        for(int s : new int[]{-1,1}) {
            c.save(); c.scale(s,1);
            box(color,13,4,25,14,4);
            oval(color,26,10,5,7);
            box(GLASS,4,19,14,31,3);
            box(color,4,27,19,34,3);
            c.restore();
        }
        box(color,-16,-2,16,23,6);
        box(color,-23,-25,23,2,8);
        face(0,-14,11);
        line(at(-7,10).l(6,10)); line(at(-7,15).l(6,15));
        end();

        begin(8,68,330,38,40);
        line(at(0,1).l(-20,36)); line(at(0,1).l(20,36)); line(at(0,1).l(0,32));
        c.rotate(-35);
        box(GLASS,-28,-10,-13,2,3);
        shape(color,at(-17,-12).l(33,-21).l(33,12).l(-17,4));
        box(color,26,-22,35,13,3);
        oval(GLASS,0,6,5,5);
        end();

        begin(4,177,328,44,38);
        line(at(-27,4).l(-27,-27));
        oval(color,-27,-29,5,5);
        box(color,-15,-22,22,10,8);
        box(GLASS,-8,-16,15,-5,3);
        box(color,-38,0,38,21,7);
        line(at(-12,8).l(14,8)); line(at(-12,13).l(14,13));
        for(int x : new int[]{-25,0,25}) {
            oval(0xff907978,x,24,11,11);
            oval(color,x,24,5,5);
        }
        end();

        begin(11,275,341,32,33);
        spot(0xff92817c,0,23,31,8);
        stroke(INK,5,at(0,22).q(-3,-3,7,-14));
        shape(color,at(1,11).q(-27,18,-30,-12).q(-3,-15,1,11));
        shape(color,at(2,-3).q(-4,-30,29,-29).q(30,-1,2,-3));
        line(at(0,10).l(-17,-3)); line(at(2,-3).l(17,-19));
        end();
    }
}
