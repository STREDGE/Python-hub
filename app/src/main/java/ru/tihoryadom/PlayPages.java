package ru.tihoryadom;

import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;

/** Two 360 by 390 coloring sheets. All coordinates passed to target are untransformed. */
final class PlayPages {
    private static final int INK=0xff523932, OAT=0xffebd5b3, WOOD=0xffb88972,
            ROSE=0xffdca59c, LILAC=0xffac9eb1, GLASS=0xffb9c9cc, RUBBER=0xff766468;
    private final Paint pen = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final Canvas c;
    private final ColoringPage page;

    static void draw(Canvas c, ColoringPage p, int variant) {
        PlayPages sheet = new PlayPages(c,p);
        c.save();
        c.clipRect(0,0,360,390);
        if (variant == 0) sheet.room();
        else sheet.city();
        c.restore();
    }

    private PlayPages(Canvas canvas, ColoringPage page) {
        c = canvas;
        this.page = page;
        pen.setStrokeCap(Paint.Cap.ROUND);
        pen.setStrokeJoin(Paint.Join.ROUND);
    }

    private int begin(int i, int x, int y, int rx, int ry) {
        page.target(i,x,y,rx,ry);
        c.save();
        c.translate(x,y);
        return page.fill(i);
    }

    private void end() { c.restore(); }

    private void fill(int color) {
        pen.setStyle(Paint.Style.FILL);
        pen.setColor(color);
    }

    private void stroke(int color, float width) {
        pen.setStyle(Paint.Style.STROKE);
        pen.setColor(color);
        pen.setStrokeWidth(width);
    }

    private void flat(int color, float l,float t,float r,float b,float radius) {
        fill(color);
        c.drawRoundRect(l,t,r,b,radius,radius,pen);
    }

    private void box(int color,float l,float t,float r,float b,float radius) {
        flat(color,l,t,r,b,radius);
        stroke(INK,2.3f);
        c.drawRoundRect(l,t,r,b,radius,radius,pen);
    }

    private void spot(int color,float x,float y,float rx,float ry) {
        fill(color);
        c.drawOval(x-rx,y-ry,x+rx,y+ry,pen);
    }

    private void oval(int color,float x,float y,float rx,float ry) {
        spot(color,x,y,rx,ry);
        stroke(INK,2.3f);
        c.drawOval(x-rx,y-ry,x+rx,y+ry,pen);
    }

    private void line(int color,float width,float x,float y,float u,float v) {
        stroke(color,width);
        c.drawLine(x,y,u,v,pen);
    }

    private void move(float x, float y) {
        path.rewind();
        path.moveTo(x,y);
    }

    private void finish(int color) {
        path.close();
        fill(color);
        c.drawPath(path,pen);
        stroke(INK,2.4f);
        c.drawPath(path,pen);
    }

    private void poly(int color,float... xy) {
        move(xy[0],xy[1]);
        for(int i=2;i<xy.length;i+=2) path.lineTo(xy[i],xy[i+1]);
        finish(color);
    }

    private void curve(int color,float width,float x,float y,float u,float v,float endX,float endY) {
        move(x,y);
        path.quadTo(u,v,endX,endY);
        stroke(color,width);
        c.drawPath(path,pen);
    }

    private void glint(float x,float y,float length) {
        line(0x70ffe5be,2.5f,x,y,x+length,y);
    }

    private void face(float y) {
        spot(INK,-8,y,1.9f,2.5f);
        spot(INK,8,y,1.9f,2.5f);
        spot(OAT,0,y+7,9,6);
        spot(INK,0,y+5,3,2);
        line(INK,1.4f,0,y+6,0,y+9);
        curve(INK,1.4f,-4,y+8,0,y+11,4,y+8);
    }

    private void room() {
        flat(0xffefd9c5,0,0,360,390,0);
        for(int x=5;x<360;x+=18) flat(0xffe6c6b3,x,0,x+6,282,3);
        flat(0xffcca58a,0,277,360,390,0);
        for(int x=-90;x<=450;x+=60) line(0xffb78f7c,1.5f,180+(x-180)*.65f,277,x,390);
        for(int y=297;y<390;y+=40) line(0xffb78f7c,1.5f,0,y,360,y);
        for(int x:new int[]{21,319}) box(WOOD,x,265,x+19,298,5);
        box(0xffc28e6c,6,6,354,284,14);
        flat(0xfff0d7b6,15,16,345,275,8);
        for(int y:new int[]{16,97,190}) {
            flat(0x19a35f48,15,y,345,y+11,4);
            for(int x=34;x<345;x+=31) line(0x1db47464,1.2f,x,y+1,x,y+76);
        }
        flat(0xffc69271,176,15,184,90,3);
        flat(0xffc69271,93,97,101,182,3);
        flat(0xffc69271,259,97,267,182,3);
        flat(0xffc69271,176,188,184,275,3);
        for(int y:new int[]{87,179,271}) {
            box(0xffdcaf83,4,y,356,y+11,5);
            line(0xffebc69f,2,12,y+3,348,y+3);
            for(int x:new int[]{14,346}) spot(WOOD,x,y+6,2,2);
        }
        spot(0xffb18c7b,180,339,175,48);
        spot(0xff8e9997,180,336,175,48);
        spot(0xffded8bb,180,336,167,43);
        spot(0xffb4c6bc,180,336,160,40);
        for(int x:new int[]{66,180,294}) spot(0x351e3028,x,361,38,5);

        int k = begin(0,54,54,34,34); // Teddy bear
        for(int s=-1;s<=1;s+=2) {
            oval(k,17*s,-22,9,9);
            spot(ROSE,17*s,-22,5,5);
            oval(k,22*s,9,8,11);
        }
        oval(k,0,11,18,18);
        for(int s=-1;s<=1;s+=2) {
            oval(k,15*s,23,10,8);
            spot(0x66ffe2ba,15*s,24,5,4);
        }
        oval(k,0,-10,22,18);
        face(-14);
        spot(INK,0,15,2,2);
        end();

        k=begin(5,137,55,33,33); // Stacking rings
        box(WOOD,-30,23,30,30,3);
        for(int j=0;j<4;j++) {
            int w=28-5*j, top=9-11*j;
            box(k,-w,top,w,top+14,7);
            glint(-w+6,top+4,7);
        }
        oval(k,0,-24,7,7);
        end();

        k=begin(12,222,55,35,33); // Rubber duck
        move(-18,-1);
        path.cubicTo(-29,-30,10,-41,10,-9);
        path.lineTo(9,0);
        path.quadTo(25,4,30,-5);
        path.cubicTo(34,24,11,32,-14,25);
        path.quadTo(-35,17,-18,-1);
        finish(k);
        poly(0xffdb9564,-18,-11,-32,-7,-19,-2);
        spot(INK,-9,-14,2.7f,3);
        curve(INK,1.9f,-5,9,2,24,18,7);
        glint(-5,-21,5);
        end();

        k=begin(9,305,52,34,36); // Toy robot
        line(INK,2.4f,0,-30,0,-22);
        oval(ROSE,0,-30,4,4);
        for(int s=-1;s<=1;s+=2) {
            box(RUBBER,s*12-7,22,s*12+7,32,3);
            box(k,s*25-5,3,s*25+5,20,5);
        }
        box(k,-18,-3,18,25,5);
        box(k,-23,-24,23,1,7);
        for(int x:new int[]{-11,11}) {
            oval(OAT,x,-13,4.5f,4.5f);
            spot(INK,x,-13,1.7f,1.7f);
        }
        curve(INK,1.8f,-5,-6,0,-3,5,-6);
        flat(0x85e2d3bb,-10,8,10,16,3);
        for(int x=-5;x<=5;x+=5) line(INK,1.5f,x,10,x,14);
        end();

        k=begin(1,54,146,34,33); // Drum
        line(INK,3,-23,-29,12,-10);
        line(INK,3,22,-29,-9,-11);
        oval(WOOD,-23,-29,3.8f,3.8f);
        oval(WOOD,22,-29,3.8f,3.8f);
        box(k,-28,-14,28,25,5);
        for(int x=-26;x<=14;x+=13) {
            int up=(x+26)%26;
            line(0xfff2d5a5,2.6f,x,up==0?-5:19,x+13,up==0?19:-5);
        }
        oval(OAT,0,-13,28,7);
        box(k,-29,20,29,28,4);
        end();

        k=begin(10,139,145,35,34); // Spinning top
        c.rotate(-12);
        box(WOOD,-5,-25,5,-5,4);
        oval(k,0,-25,9,4);
        poly(WOOD,-5,18,0,31,5,18);
        move(-30,-4);
        path.cubicTo(-25,-20,25,-20,30,-4);
        path.quadTo(28,9,0,23);
        path.quadTo(-28,9,-30,-4);
        finish(k);
        curve(INK,1.7f,-30,-4,0,7,30,-4);
        curve(0xa6ffe5be,3.5f,-25,4,0,14,25,4);
        glint(-13,-9,8);
        end();

        k=begin(6,221,145,36,33); // Elephant
        curve(INK,2,20,-7,31,-11,32,6);
        for(int x:new int[]{-9,15}) box(k,x-6,9,x+6,28,3);
        oval(k,3,0,24,19);
        move(-25,-8);
        path.cubicTo(-26,-29,7,-28,4,-3);
        path.quadTo(2,8,-14,9);
        path.cubicTo(-14,28,-34,24,-33,10);
        path.lineTo(-27,10);
        path.quadTo(-22,19,-25,-8);
        finish(k);
        oval(k,5,-12,12,16);
        curve(0x75ead5bb,3,4,-21,14,-20,10,-9);
        spot(INK,-17,-8,2.2f,2.4f);
        end();

        k=begin(14,305,141,32,37); // Bunny
        for(int s=-1;s<=1;s+=2) {
            oval(k,s*10,-19,7,16);
            spot(ROSE,s*10,-21,3,9);
            oval(k,s*20,13,7,9);
        }
        oval(k,0,18,17,15);
        oval(k,0,0,22,16);
        face(-3);
        for(int s=-1;s<=1;s+=2) {
            oval(k,s*13,29,9,5);
            line(INK,1.3f,s*14,2,s*25,1);
            line(INK,1.3f,s*14,5,s*24,8);
        }
        end();

        k=begin(7,54,236,36,34); // Little dinosaur
        for(int j=0;j<3;j++) {
            int x=-15+j*11;
            poly(k,x-6,-6,x,-18+j*2,x+7,-7);
        }
        move(-31,-3);
        path.quadTo(-25,4,-15,-6);
        path.quadTo(-4,-13,7,-5);
        path.lineTo(8,-21);
        path.cubicTo(7,-34,33,-33,32,-19);
        path.quadTo(32,-10,20,-11);
        path.lineTo(20,25); path.lineTo(10,25); path.lineTo(8,16);
        path.lineTo(-6,16); path.lineTo(-7,25); path.lineTo(-18,25);
        path.lineTo(-18,13); path.quadTo(-31,11,-31,-3);
        finish(k);
        spot(INK,21,-23,2,2);
        curve(INK,1.6f,24,-17,27,-15,31,-17);
        for(int j=0;j<3;j++) spot(0x85f3dfae,-10+j*7,4+j%2*4,2.6f,2.6f);
        end();

        k=begin(2,137,236,37,32); // Teapot
        curve(INK,8,13,-8,43,-5,17,14);
        curve(k,4,13,-8,43,-5,17,14);
        poly(k,-15,14,-34,-10,-27,-10,-12,-2);
        oval(k,0,6,21,19);
        oval(k,0,-13,16,5);
        oval(k,0,-21,5,5);
        curve(0x70ffe5be,3,-14,6,-13,13,-9,15);
        end();

        bus(13,222,241);

        k=begin(3,305,236,34,34); // Present
        for(int s=-1;s<=1;s+=2) {
            move(0,-14); path.cubicTo(s*21,-48,s*31,-15,0,-14); finish(ROSE);
        }
        box(k,-24,-10,24,28,4);
        box(k,-27,-16,27,-5,3);
        box(OAT,-5,-16,5,28,1);
        oval(ROSE,0,-17,5,5);
        end();

        k=begin(11,66,330,37,36); // Steam engine
        box(k,-30,-24,-3,16,3);
        box(k,-34,-29,1,-22,3);
        box(GLASS,-24,-17,-9,-5,2);
        box(k,14,-16,25,3,3);
        box(k,10,-20,29,-14,2);
        box(k,-6,-2,31,18,5);
        box(WOOD,-32,12,34,20,3);
        wheel(-17,21,11);
        wheel(19,22,8);
        end();

        car(4,180,334,false);

        k=begin(8,294,331,35,35); // Ball
        oval(k,0,0,32,32);
        curve(INK,2,-31,-7,-5,-18,18,26);
        curve(INK,2,-22,-23,-9,26,26,18);
        curve(INK,2,8,-31,17,-6,-20,25);
        curve(0x8beedabd,3,-18,-15,-13,-22,-5,-23);
        end();
    }

    private void wheel(float x,float y,float r) {
        oval(RUBBER,x,y,r,r);
        spot(OAT,x,y,r*.44f,r*.44f);
    }

    private void bus(int id,int x,int y) {
        int k=begin(id,x,y,37,29);
        box(k,-33,-20,33,17,7);
        for(int j=0;j<4;j++) {
            int u=-28+15*j;
            box(GLASS,u,-15,u+11,-3,2);
            glint(u+3,-12,4);
        }
        line(0x7cebd5ab,2,-29,4,28,4);
        flat(OAT,27,8,33,13,2);
        wheel(-20,17,8);
        wheel(20,17,8);
        end();
    }

    private void car(int id,int x,int y,boolean taxi) {
        int k=begin(id,x,y,37,32);
        if(taxi) box(OAT,-10,-27,4,-21,2);
        move(-31,-3); path.lineTo(-23,-4);
        path.quadTo(-20,-23,-10,-23);
        path.lineTo(3,-23); path.quadTo(13,-22,17,-6);
        path.quadTo(35,-5,34,8); path.quadTo(34,17,28,17);
        path.lineTo(-30,17); path.quadTo(-37,17,-31,-3); finish(k);
        box(GLASS,-17,-18,-5,-6,3);
        poly(GLASS,0,-18,6,-18,12,-6,0,-6);
        line(INK,1.9f,-8,1,-3,1);
        spot(OAT,29,5,3,4);
        wheel(-19,16,9);
        wheel(19,16,9);
        end();
    }

    private void city() {
        fill(0xffeadac4);
        pen.setShader(new LinearGradient(0,0,0,268,0xffc7cfdf,0xfff0d7b6,Shader.TileMode.CLAMP));
        c.drawRect(0,0,360,270,pen);
        pen.setShader(null);
        // Faint air currents and distant rooftops.
        for(int x:new int[]{-27,78,201,293}) {
            int y=26 + (x+30)%75;
            curve(0x66fae7cd,2.4f,x,y,x+13,y-5,x+38,y);
            line(0x5ffae7cd,2,x+17,y+5,x+46,y+5);
        }
        for(int x=-5;x<360;x+=27) {
            int y=162+((x+10)*13)%41;
            flat(0xffc8b3ab,x,y,x+25,264,3);
            flat(0xffc8b3ab,x+6,y-8,x+13,y+1,2);
            for (int j=0;j<5;j++) {
                flat(0xffd9c6b7,x+5,y+7+12*j,x+10,y+13+12*j,1);
                flat(0xffd9c6b7,x+15,y+7+12*j,x+20,y+13+12*j,1);
            }
        }
        flat(0xffdbc4ab,0,256,360,390,0);
        flat(0xff91858a,0,291,360,388,0);
        for(int x=0;x<360;x+=30) {
            flat(0xffb49a89,x,281,x+29,294,2);
            flat(0xffe6cdb1,x,281,x+29,289,2);
        }
        for(int x=-10;x<360;x+=61) flat(0xffdfcbb5,x,366,x+33,371,2);
        flat(0xffbaa493,0,384,360,390,0);

        int k=begin(5,55,47,33,37); // Balloon
        line(INK,1.9f,-11,11,-7,26);
        line(INK,1.9f,11,11,7,26);
        box(WOOD,-8,23,8,34,3);
        move(0,-34);
        path.cubicTo(-32,-34,-38,-4,-10,16);
        path.lineTo(10,16);
        path.cubicTo(38,-4,32,-34,0,-34);
        finish(k);
        for(int s=-1;s<=1;s+=2) curve(INK,1.7f,0,-34,s*21,-20,s*5,16);
        glint(-5,-21,7);
        end();

        k=begin(14,167,47,37,26); // Airship
        poly(k,-18,-3,-35,-16,-31,0,-35,14,-17,6);
        box(WOOD,-9,10,15,21,4);
        oval(k,4,-1,30,17);
        curve(LILAC,2,-24,-4,4,-15,31,-5);
        curve(LILAC,2,-23,6,5,15,30,6);
        for(int i=-4;i<=10;i+=7) spot(INK,i,18,1.4f,1.4f);
        end();

        k=begin(12,288,46,37,30); // Helicopter
        line(INK,2.3f,9,-14,9,-24);
        line(INK,3.2f,-16,-24,33,-24);
        line(INK,2.2f,1,16,-2,23);
        line(INK,2.2f,16,16,19,23);
        line(INK,2.8f,-8,23,24,23);
        poly(k,-6,10,-30,-2,-30,-11,-4,-5);
        oval(k,10,2,22,17);
        move(13,-11);path.quadTo(26,-9,28,2);path.lineTo(13,2);finish(GLASS);
        box(GLASS,-4,-8,6,2,3);
        line(INK,2.3f,-34,-14,-24,1);
        line(INK,2.3f,-34,0,-24,-14);
        spot(ROSE,-29,-7,3,3);
        end();

        k=begin(9,49,133,33,36); // Kite
        curve(INK,1.7f,-3,13,-24,20,-11,34);
        poly(ROSE,-24,20,-13,27,-25,30);
        poly(ROSE,-5,20,-14,27,-4,30);
        poly(k,7,-34,29,-10,-5,19,-27,-18);
        line(INK,1.6f,7,-33,-5,18);
        line(INK,1.6f,-26,-18,28,-10);
        end();

        k=begin(1,136,130,37,31); // Airplane
        c.rotate(-10);
        poly(k,-5,-4,-18,-25,-7,-24,15,-5);
        move(-32,-15);path.lineTo(-25,-15);path.lineTo(-17,-6);
        path.lineTo(19,-6);path.quadTo(36,-4,31,5);
        path.quadTo(23,10,-25,5);path.close();finish(k);
        poly(k,-4,4,-17,24,-6,24,15,4);
        for(int j=0;j<4;j++) spot(GLASS,-12+8*j,-1,2,2);
        line(INK,2.2f,32,-9,32,12);
        end();

        k=begin(0,225,129,33,37); // Parachute with a little parcel
        for(int x:new int[]{-29,-10,10,29}) line(INK,1.5f,x,6,x/5f,24);
        move(-30,7);
        path.cubicTo(-29,-43,29,-43,30,7);
        path.quadTo(20,-1,10,7);path.quadTo(0,-1,-10,7);path.quadTo(-20,-1,-30,7);
        finish(k);
        for(int s=-1;s<=1;s+=2) curve(INK,1.6f,0,-30,11*s,-17,10*s,6);
        box(k,-9,19,9,33,2);
        line(OAT,2,0,21,0,31);
        end();

        line(0xff776361,2.6f,264,101,360,81);
        k=begin(6,310,126,34,36); // Cable car
        line(INK,3.4f,0,-34,0,-17);
        oval(RUBBER,0,-35,4,4);
        box(k,-27,-19,27,28,12);
        box(k,-24,-22,24,-15,3);
        for(int j=0;j<3;j++) box(GLASS,-21+15*j,-11,-9+15*j,3,2);
        line(OAT,2,-20,12,20,12);
        end();

        for(int x:new int[]{48,134,225,312}) spot(0x306d5152,x,264,41,5);
        k=begin(2,48,228,35,37); // Town hall
        box(k,-25,-13,25,36,2);
        poly(k,-31,-13,0,-36,31,-13);
        oval(OAT,0,-3,11,11);
        line(INK,1.9f,0,-9,0,-3);
        line(INK,1.9f,0,-3,5,0);
        box(WOOD,-8,17,8,36,2);
        for(int x:new int[]{-19,13}) flat(GLASS,x,15,x+6,25,1);
        end();

        k=begin(7,134,227,36,37); // Stepped apartment house
        box(k,-30,-19,30,37,2);
        box(k,-19,-29,19,-16,2);
        box(k,-8,-35,8,-27,2);
        for(int y:new int[]{-10,3,16}) for(int x:new int[]{-23,-10,3,16}) {
            if(y==16 && Math.abs(x+3)<10) continue;
            flat(GLASS,x,y,x+7,y+8,1);
            line(INK,1.3f,x-1,y+8,x+8,y+8);
        }
        box(RUBBER,-7,19,7,37,2);
        end();

        k=begin(13,225,234,37,31); // Corner shop
        box(k,-31,-20,31,30,2);
        box(GLASS,-24,5,1,22,2);
        box(WOOD,9,5,24,30,2);
        spot(OAT,13,18,1.6f,1.6f);
        box(k,-27,-28,27,-20,3);
        poly(k,-30,-15,30,-15,34,-1,-34,-1);
        for(int x=-27;x<=28;x+=13) oval(k,x,-1,6.6f,4.7f);
        line(OAT,2,-19,15,-14,10);
        end();

        k=begin(10,312,227,36,37); // Domed library
        oval(k,0,-13,22,19);
        box(k,-29,-10,29,36,2);
        box(k,-32,-14,32,-7,2);
        oval(WOOD,0,-33,3,3);
        for(int x:new int[]{-19,0,19}) {
            box(GLASS,x-5,0,x+5,23,5);
            line(INK,1.4f,x-5,9,x+5,9);
        }
        box(k,-31,29,31,36,2);
        end();

        for(int x:new int[]{40,126,218,309}) spot(0x473b3035,x,351,36,5);
        k=begin(4,40,316,28,36); // Pillar mailbox
        box(RUBBER,-17,19,17,33,3);
        box(k,-18,-21,18,24,5);
        box(k,-21,-28,21,-20,4);
        flat(INK,-12,-12,12,-6,2);
        box(OAT,-8,3,8,14,2);
        line(WOOD,1,-7,4,0,9);
        line(WOOD,1,0,9,7,4);
        end();

        bus(11,126,326);

        k=begin(3,218,326,37,31); // Fire engine
        box(k,-33,-8,33,16,3);
        box(k,8,-19,32,12,4);
        box(GLASS,13,-15,28,-3,2);
        box(ROSE,14,-24,24,-19,2);
        line(INK,2,-25,-9,-25,-15);
        line(INK,2,-4,-9,-4,-15);
        box(WOOD,-33,-23,5,-15,1);
        for(int x=-29;x<4;x+=7) line(OAT,2,x,-21,x,-17);
        oval(RUBBER,-12,2,7,7);
        spot(ROSE,-12,2,3,3);
        wheel(-20,16,8);
        wheel(21,16,8);
        end();

        car(8,309,326,true);
    }
}
