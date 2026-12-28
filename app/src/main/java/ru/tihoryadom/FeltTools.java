package ru.tihoryadom;

import android.graphics.*;
import java.util.Random;

/** Small felt props. Each high-resolution layer is painted once, then posed as a unit. */
final class FeltTools {
    private static final int CREAM=0xfffff1cf, MOSS=0xff4c6748;
    private static final int SCALE=4;
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private static float sin(float t){return (float)Math.sin(t);}
    private static float cos(float t){return (float)Math.cos(t);}

    private void put(Canvas c,Bitmap b,float x,float y,float angle) {
        c.save();c.translate(x,y);c.rotate(angle);
        c.scale(1f/SCALE,1f/SCALE);
        c.drawBitmap(b,-b.getWidth()*.5f,-b.getHeight()*.5f,p);
        c.restore();
    }

    private static final class Touch {
        static final Bitmap[] HANDS={hand(0xffbfd571,0xff617432),hand(0xffffce72,0xffbd6226),
            hand(0xffc7d17a,0xff577938),hand(0xfff1d092,0xff996437)};
        static Bitmap hand(int top,int base){
            Layer a=new Layer(32,26);
            a.oval(1,3,11,8,0x56372b18,0x00372b18);
            a.oval(4,-5,4,4,top,base);
            a.oval(0,0,10,7.8f,top,base);
            for(int i=1;i<3;i++)a.line(0x71412f21,.85f,-3*i,1,-3*i+1,4);
            return a.finish();
        }
    }

    private static final class Lens {
        static final Bitmap IMAGE=make();
        static Bitmap make(){
            Layer a=new Layer(82,84);
            a.line(0xff593f30,10,-16,16,-32,37);
            a.line(0xffa46442,7,-16,16,-32,37);
            a.line(0xffdb9763,2,-19,18,-32,34);
            a.line(0xffffdc93,3,-23,18,-17,23);
            a.oval(0,1,25,25,0xff7b996c,0xff384c3f);
            a.oval(0,-1,24,24,0xffcbdbad,0xff627e60);
            a.oval(0,0,21,21,0xff9a794f,0xffffdba1);
            a.c.drawCircle(0,0,19,a.clear());
            a.oval(0,0,19,19,0x30edf9ff,0xa478b7bb);
            a.stroke(0xd0ffffef,2.5f);
            a.c.drawArc(-15,-15,15,15,195,68,false,a.p);
            a.line(0xbaffffef,2,7,-9,-8,6);
            a.line(0x92ffffef,1,9,-3,3,3);
            return a.finish();
        }
    }

    void lens(Canvas c,int kind,float x,float t){
        float y=119+21*sin(t);
        x-=64+12*cos(t);
        put(c,Lens.IMAGE,x,y,0);
        put(c,Touch.HANDS[kind],x-23,y+26,-47);
    }

    private static final class Call {
        static final Bitmap DEVICE=device(), CHAT=chat();
        static Bitmap device(){
            Layer a=new Layer(42,58);
            a.box(-16,-24,17,26,6,0xff4c5844,0xff394233);
            a.box(-16,-26,15,24,6,0xff97ac84,0xff526a53);
            a.box(-13,-20,12,16,3,0xfffff9e3,0xffe6d3ac);
            a.line(0xff41543c,2,-4,-23,3,-23);
            a.oval(0,20,2.3f,2.3f,CREAM,MOSS);
            a.heart(0,-2,8);
            return a.finish();
        }
        static Bitmap chat(){
            Layer a=new Layer(54,36);
            a.line(0xffdbc9a6,7,10,8,17,14);
            a.box(-23,-13,23,14,13,0xfffcede4,0xffc1a076);
            a.box(-23,-14,23,11,13,0xfffffff0,CREAM);
            return a.finish();
        }
    }

    void phone(Canvas c,int kind,float x,float t){
        float y=152+4*sin(t);
        put(c,Call.DEVICE,x-41,y,-12);
        put(c,Touch.HANDS[kind],x-51,y+12,14);
        y=75+5*sin(t);
        put(c,Call.CHAT,x-82,y,4);
        p.setColor(MOSS);
        for(int i=0;i<3;i++)c.drawCircle(x-92+i*10,y+2*sin(2*t+i),2.6f,p);
    }

    private static final class Desk {
        static final Bitmap PAGE=page(), PEN=pen();
        static Bitmap page(){
            Layer a=new Layer(156,54);
            a.box(-74,-15,74,25,7,0xffddae73,0xff885435);
            a.box(-74,-17,74,20,7,0xffefcb94,0xffbf8654);
            a.wood(-70,68,-13,18);
            a.box(-54,-16,48,20,4,0x902f2913,0x202f2913);
            a.box(-56,-20,46,16,4,0xffd6c39c,0xffa98c65);
            a.box(-56,-22,46,13,4,0xfffffcdf,0xfff7e6bc);
            for(int i=0;i<4;i++)a.line(0x50927755,.75f,-50,-15+8*i,41,-15+8*i);
            for(int i=0;i<11;i++)a.line(0xff9b7443,1.8f,-48+i*8,-24,-48+i*8,-19);
            return a.finish();
        }
        static Bitmap pen(){
            Layer a=new Layer(62,12);
            a.line(0xff58391f,1.6f,-29,0,-22,0);
            a.line(0xffdbb07d,4,-25,0,-20,0);
            a.box(-22,-4,23,4,1.5f,0xffffcf66,0xffaa5724);
            a.line(0xffffe6a3,1,-21,-2,19,-2);
            a.box(20,-4,29,4,2,0xffffaea0,0xffb7695a);
            a.box(18,-4,22,4,1,0xffffedc5,0xff938366);
            return a.finish();
        }
    }

    void write(Canvas c,int kind,float x,float t){
        put(c,Desk.PAGE,x,177,0);
        float start=x-43,tip=start+37*(1-cos(t));
        p.setColor(0xff658359);
        for(float u=start;u<=tip;u+=.8f)c.drawCircle(u,177+4*sin(u*.33f),1.1f,p);
        float y=177+4*sin(tip*.33f);
        put(c,Desk.PEN,tip+18,y-23,-52);
        put(c,Touch.HANDS[kind],tip+14,y-17,-39);
    }

    private static final class ViewOutside {
        static final Bitmap FRAME=make();
        static Bitmap make(){
            Layer a=new Layer(194,184);
            a.box(-78,-86,78,83,9,0xffe7b77d,0xff8a5638);
            a.box(-72,-80,72,78,6,0xff8fbfc1,0xfffbefd5);
            a.oval(-35,-44,23,23,0xffffea95,0xffe0993a);
            for(int i=0;i<3;i++)a.oval(16+15*i,-43-5*(i%2),18,10,0xfffffdee,0xffd3cab5);
            a.c.save();a.c.clipRect(-71,-79,71,77);
            a.oval(37,71,94,57,0xffafbf85,0xff7b975b);
            a.oval(-48,84,108,58,0xffcccb89,0xff8a9e60);
            for(int i=0;i<23;i++){
                float xx=-68+i*6,yy=52+9*sin(i*8);
                a.line(MOSS,1,xx,yy,xx+4,yy+13);
                a.oval(xx,yy,3,3,CREAM,i%2==0?0xffdda044:0xffe59978);
            }
            a.c.restore();
            a.box(-6,-82,6,78,2,0xffedc69c,0xffa76b43);
            a.box(-73,-12,73,-2,2,0xffebc28a,0xffa46d49);
            a.box(-90,76,90,90,5,0xffefcb94,0xff945d38);
            a.wood(-85,85,78,86);
            return a.finish();
        }
    }

    void window(Canvas c){put(c,ViewOutside.FRAME,99,98,0);}

    private static final class Walk {
        static final Bitmap GROUND=grass(), LEAVES=sprig();
        static Bitmap grass(){
            Layer a=new Layer(310,36);
            a.oval(0,0,153,16,0xffdce0a7,0xffaebc82);
            return a.finish();
        }
        static Bitmap sprig(){
            Layer a=new Layer(32,25);
            a.oval(-1,6,13,3,0x501b2910,0x001b2910);
            a.line(MOSS,1.4f,1,5,7,-6);
            a.leaf(-4,1,-22);
            a.leaf(7,3,19);
            a.oval(6,-6,4,4,0xffffbe80,0xffc26e42);
            return a.finish();
        }
    }

    void trail(Canvas c,float t){
        put(c,Walk.GROUND,160,188,0);
        for(int i=0;i<5;i++){
            float x=8+(310+i*62-t*62/6.2831853f)%310;
            put(c,Walk.LEAVES,x,184,9*sin(i+2*t));
        }
    }

    private static final class Music {
        static final Bitmap SAGE=note(0xffb9c68d,0xff526843), CLAY=note(0xffecaf86,0xff894c34);
        static Bitmap note(int light,int dark){
            Layer a=new Layer(28,38);
            a.line(dark,4,0,8,0,-15);
            a.line(light,1.5f,-1,8,-1,-15);
            a.oval(-5,9,7,5.6f,light,dark);
            a.stroke(dark,4);
            Path curve=new Path();
            curve.moveTo(0,-15);curve.cubicTo(3,-9,12,-10,8,-3);
            a.c.drawPath(curve,a.p);
            a.stroke(light,1.4f);a.c.drawPath(curve,a.p);
            return a.finish();
        }
    }

    void music(Canvas c,float x,float t){
        for(int i=0;i<3;i++){
            float progress=(t/6.2831853f+i/3f)%1;
            float y=135-90*progress;
            p.setAlpha((int)(255*Math.min(1,Math.min(progress,1-progress)*8)));
            put(c,i==1?Music.CLAY:Music.SAGE,x+(i==1?97:-84)+10*sin(progress*6),y,10*sin(progress*6));
        }
        p.setAlpha(255);
    }

    private static final class Layer {
        final Bitmap image;
        final Canvas c;
        final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        Layer(int w,int h){
            image=Bitmap.createBitmap(w*SCALE,h*SCALE,Bitmap.Config.ARGB_8888);
            image.setDensity(Bitmap.DENSITY_NONE);
            c=new Canvas(image);
            c.scale(SCALE,SCALE);c.translate(w*.5f,h*.5f);
            p.setStrokeCap(Paint.Cap.ROUND);
        }
        void box(float l,float t,float r,float b,float radius,int light,int dark){
            fill(new LinearGradient(l,t,l,b,light,dark,Shader.TileMode.CLAMP));
            c.drawRoundRect(l,t,r,b,radius,radius,p);
        }
        void oval(float x,float y,float w,float h,int light,int dark){
            c.save();c.translate(x,y);c.scale(w,h);
            fill(new RadialGradient(-.27f,-.41f,1.35f,light,dark,Shader.TileMode.CLAMP));
            c.drawCircle(0,0,1,p);
            c.restore();
        }
        void heart(float x,float y,float size){
            c.save();c.translate(x,y);c.scale(size/10,size/10);
            Path path=new Path();
            path.moveTo(0,10);path.cubicTo(-18,0,-8,-16,0,-6);
            path.cubicTo(8,-16,18,0,0,10);path.close();
            fill(new RadialGradient(-4,-5,15,0xffffad92,0xffa95042,Shader.TileMode.CLAMP));
            c.drawPath(path,p);
            c.restore();
        }
        void leaf(float x,float y,float angle){
            c.save();c.translate(x,y);c.rotate(angle);
            oval(0,0,7,4,0xffc4cc76,MOSS);
            line(0xffe9e4aa,.7f,-5,0,4,0);
            c.restore();
        }
        void wood(float l,float r,float top,float bottom){
            for(float y=top;y<bottom;y+=2){
                Path grain=new Path();
                grain.moveTo(l,y);grain.cubicTo(l+30,y-4,r-35,y+4,r,y);
                stroke(0x50784523,.5f);c.drawPath(grain,p);
            }
        }
        void stroke(int color,float width){
            p.setShader(null);p.setColor(color);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(width);
        }
        void line(int color,float width,float x,float y,float endX,float endY){
            stroke(color,width);c.drawLine(x,y,endX,endY,p);
        }
        Paint clear(){
            Paint clear=new Paint(Paint.ANTI_ALIAS_FLAG);
            clear.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.CLEAR));
            return clear;
        }
        void fill(Shader shader){
            p.setStyle(Paint.Style.FILL);p.setColor(Color.WHITE);p.setShader(shader);
        }
        Bitmap finish(){
            fill(new BitmapShader(Fibres.TILE,Shader.TileMode.REPEAT,Shader.TileMode.REPEAT));
            p.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP));
            new Canvas(image).drawPaint(p);
            return image;
        }
    }

    private static final class Fibres {
        static final Bitmap TILE=tile();
        static Bitmap tile(){
            Random rng=new Random(309);
            Bitmap b=Bitmap.createBitmap(160,160,Bitmap.Config.ARGB_8888);
            Canvas c=new Canvas(b);
            Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
            p.setStrokeCap(Paint.Cap.ROUND);
            for(int i=0;i<6000;i++){
                float x=rng.nextInt(160),y=rng.nextInt(160);
                p.setStrokeWidth(.8f+1.3f*rng.nextFloat());
                p.setColor(rng.nextBoolean()?0x48fff6e3:0x39312612);
                c.drawLine(x,y,x+8*rng.nextFloat()-4,y+6*rng.nextFloat()-4,p);
            }
            return b;
        }
    }
}
