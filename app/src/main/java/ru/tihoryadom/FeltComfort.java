package ru.tihoryadom;

import android.graphics.*;
import java.util.Random;

/** Wool wraps and a tactile swatch. All artwork is cached at four samples per design unit. */
final class FeltComfort {
    private static final int SCALE=4;
    private static final Shader.TileMode CLAMP=Shader.TileMode.CLAMP;
    private static final class Wrap {
        static final Bitmap IMAGE=new Art(180,100,90,16).wrap();
        static final Bitmap HEART=new Art(26,26,13,13).heart();
    }
    private static final class Table {
        static final Bitmap IMAGE=new Art(224,74,112,8).table();
    }
    private static final class Paws {
        static final Bitmap[] IMAGE={
            paw(0xffcbdc78,0xff85993d,0xff52652a), paw(0xffffd477,0xffe99434,0xffad5b21),
            paw(0xffc2d973,0xff7d9a41,0xff47632c), paw(0xffffdf9d,0xffc99e61,0xff906338)
        };
        static Bitmap paw(int light,int mid,int edge) {
            return new Art(44,34,22,16).hand(light,mid,edge);
        }
    }
    private final Paint image=new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);

    private void stamp(Canvas c,Bitmap b,float left,float top,float sx,float sy) {
        c.save();
        c.translate(left,top);
        c.scale(sx/SCALE,sy/SCALE);
        c.drawBitmap(b,0,0,image);
        c.restore();
    }

    private void hand(Canvas c,int kind,float x,float y,float tilt,int side) {
        c.save();
        c.translate(x,y);
        c.rotate(tilt);
        c.scale(side,1);
        stamp(c,Paws.IMAGE[kind],-22,-16,1,1);
        c.restore();
    }

    void blanket(Canvas c,int kind,float x,float phase) {
        float snug=.5f-.5f*(float)Math.cos(phase);
        float top=(kind==1?147:kind==3?124:kind==2?122:131)-5*snug;
        float height=(198-top)/70f;
        stamp(c,Wrap.IMAGE,x-90,top-16*height,1,height);
        float grip=43-15*snug;
        hand(c,kind,x-grip,top+(16+7*snug)*height,22-9*snug,1);
        hand(c,kind,x+grip,top+(16+6*snug)*height,-24+9*snug,-1);
        stamp(c,Wrap.HEART,x+71,69-9*snug,.86f,.86f);
        stamp(c,Wrap.HEART,x+88,54-6*snug,.54f,.54f);
    }

    void fabric(Canvas c,int kind,float x,float phase) {
        stamp(c,Table.IMAGE,x-112,135,1,1);
        float glide=(float)Math.sin(phase);
        float press=(float)Math.cos(phase);
        hand(c,kind,x+40,155-1.6f*glide,-19,-1);
        hand(c,kind,x-15+24*glide,157+2*press,17+12*press,1);
    }

    /** Short, interlaced light and dark fibres. Shared by the pile, binding and paws. */
    private static final class Nap {
        static final Bitmap TILE=tile();
        private static Bitmap tile() {
            Bitmap b=Bitmap.createBitmap(192,192,Bitmap.Config.ARGB_8888);
            Canvas c=new Canvas(b);
            Random rng=new Random(471);
            Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
            p.setStrokeCap(Paint.Cap.ROUND);
            for (int i=0;i<8600;i++) {
                float x=rng.nextFloat()*192, y=rng.nextFloat()*192;
                float dx=rng.nextFloat()*10-5, dy=rng.nextFloat()*6-4;
                p.setStrokeWidth(.6f+1.6f*rng.nextFloat());
                p.setColor(rng.nextBoolean()?0x48fffce9:0x343a291c);
                c.drawLine(x,y,x+dx,y+dy,p);
            }
            return b;
        }
    }

    private static final class Art {
        final Bitmap bitmap;
        final Canvas c;
        final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        final Path path=new Path();
        final Random rng=new Random(5119);
        final BitmapShader pile=new BitmapShader(Nap.TILE,Shader.TileMode.REPEAT,Shader.TileMode.REPEAT);

        Art(int width,int height,int originX,int originY) {
            bitmap=Bitmap.createBitmap(width*SCALE,height*SCALE,Bitmap.Config.ARGB_8888);
            bitmap.setDensity(Bitmap.DENSITY_NONE);
            c=new Canvas(bitmap);
            c.scale(SCALE,SCALE);
            c.translate(originX,originY);
            Matrix m=new Matrix();
            m.setScale(1f/SCALE,1f/SCALE);
            pile.setLocalMatrix(m);
            p.setStrokeJoin(Paint.Join.ROUND);
            p.setStrokeCap(Paint.Cap.ROUND);
        }

        void paint(int color,float width) {
            p.setShader(null);
            p.setColor(color);
            p.setStyle(width==0?Paint.Style.FILL:Paint.Style.STROKE);
            p.setStrokeWidth(width);
        }
        void linear(float x,float y,float u,float v,int... colors) {
            paint(Color.WHITE,0);
            p.setShader(new LinearGradient(x,y,u,v,colors,null,CLAMP));
        }
        void wool(float width) {
            paint(Color.WHITE,width);
            p.setShader(pile);
            c.drawPath(path,p);
        }
        void shadow(float x,float y,float w,float h,int pigment) {
            c.save();c.translate(x,y);c.scale(w,h);
            paint(Color.WHITE,0);
            p.setShader(new RadialGradient(0,0,1,pigment,pigment & 0x00ffffff,CLAMP));
            c.drawCircle(0,0,1,p);
            c.restore();
        }
        void seam(float width) {
            c.save();c.translate(0,2.1f);
            paint(0x67503f27,width+3);c.drawPath(path,p);
            c.restore();
            paint(0xffb49d76,width+1);c.drawPath(path,p);
            paint(0xffe3cda5,width);c.drawPath(path,p);
            c.save();c.translate(0,-1.2f);
            paint(0xfffff1cf,width*.70f);c.drawPath(path,p);
            c.restore();
            PathMeasure curve=new PathMeasure(path,false);
            float[] xy=new float[2];
            for(float i=0;i<curve.getLength();i+=.65f) {
                curve.getPosTan(i,xy,null);
                float y=xy[1]+(rng.nextFloat()-.5f)*width;
                paint(y<xy[1]?0xbaffffe6:0x80987e53,.5f);
                c.drawOval(xy[0]-.7f,y-.8f,xy[0]+.7f,y+.8f,p);
            }
            wool(width+1);
        }

        // Curved warp and weft follow the folds. A warm cream overcheck crosses the sage.
        void plaid(boolean wrap) {
            c.save();c.clipPath(path);
            Path thread=new Path();
            for(int i=-5;i<=5;i++) {
                float x=i*18, y=i*16;
                thread.rewind();
                thread.moveTo(x,-12);
                thread.cubicTo(x*.95f,14,x*1.14f+5,35,x*1.03f-4,78);
                stripe(thread);
                thread.rewind();
                thread.moveTo(-92,y);
                thread.quadTo(0,y+(wrap?23:5),92,y-2);
                stripe(thread);
            }
            float w=wrap?82:62;
            linear(-w,0,w,0,0xae2b3722,0x33ffffd2,0x89445739,0x34fffff4,
                0x186c7544,0x5994a173,0x80404f34,0x53fffcd5,0xa12a3725);
            c.drawRect(-90,-15,90,85,p);
            if(!wrap) {
                linear(0,0,0,50,0x60475835,0x16fff9cc,0x7affffea,0x7033482d,0x161b2c12,0x6351633e);
                c.drawRect(-75,-5,75,60,p);
            }
            c.restore();
            wool(0);
            wool(1.7f);
        }

        void stripe(Path thread) {
            paint(0x7afff4ce,6);c.drawPath(thread,p);
            paint(0x3e667956,1.3f);c.drawPath(thread,p);
            c.save();c.translate(6,5);
            paint(0x99526845,1.3f);c.drawPath(thread,p);
            c.translate(2,2);
            paint(0x9ffff6cf,.7f);c.drawPath(thread,p);
            c.restore();
        }

        Bitmap wrap() {
            shadow(0,67,86,13,0x9c5b452d);
            path.moveTo(-68,0);
            path.cubicTo(-38,16,39,18,68,-1);
            path.cubicTo(84,4,91,62,60,68);
            path.cubicTo(30,75,-41,74,-63,68);
            path.cubicTo(-90,59,-82,6,-68,0);
            path.close();
            linear(0,1,0,73,0xff788764,0xffb2c09f,0xffc6d1b3,0xffa4b898,0xff708061);
            c.drawPath(path,p);
            plaid(true);
            path.rewind();
            path.moveTo(-67,1);
            path.cubicTo(-49,15,-9,24,52,40);
            seam(10);
            path.rewind();
            path.moveTo(69,0);
            path.cubicTo(80,16,29,60,-53,69);
            path.cubicTo(-18,50,37,35,69,0);
            linear(29,13,47,51,0xff657659,0xffb5c5a1,0xff8a9e77);
            c.drawPath(path,p);
            plaid(true);
            path.rewind();
            path.moveTo(67,1);
            path.cubicTo(50,22,14,42,-53,68);
            seam(10);
            return bitmap;
        }

        Bitmap table() {
            shadow(0,49,109,9,0x7650351a);
            linear(0,14,0,47,0xff603a20,0xff825131,0xffa47147,0xff724226);
            c.drawRoundRect(-103,15,103,47,5,5,p);
            linear(0,4,0,27,0xffbd8655,0xffe6bf8c,0xfff1cc98,0xffbc804a,0xff79441f);
            c.drawRoundRect(-107,4,107,27,6,6,p);
            for(int i=0;i<130;i++) {
                float y=6+rng.nextFloat()*37;
                float x=-102+rng.nextFloat()*170;
                float k=rng.nextFloat()*5-2.5f;
                path.rewind();path.moveTo(x,y);
                path.cubicTo(x+10,y-k,x+22,y+k,x+34,y);
                paint(i%2==0?0x48ffdeb2:0x42673a1d,.16f+rng.nextFloat()*.45f);
                c.drawPath(path,p);
            }
            paint(0x9ffff2c3,1.3f);c.drawLine(-103,16,103,16,p);
            paint(0x68593624,0);c.drawRoundRect(-60,3,65,48,5,5,p);
            for(int i=0;i<24;i++) {
                float x=-55+i*4.8f;
                float end=54+rng.nextFloat()*4;
                float drift=rng.nextFloat()*3-1;
                paint(0x57623a22,4);c.drawLine(x,41,x+drift+1,end+1,p);
                paint(0xffcbb38e,3.8f);c.drawLine(x,41,x+drift,end,p);
                for(int j=-1;j<2;j++) {
                    paint(j==1?0xffead5b0:0xffffedc6,.85f);
                    c.drawLine(x+j,43,x+drift+j*1.6f,end+rng.nextFloat()*1.7f,p);
                }
            }
            path.rewind();
            path.moveTo(-55,0);
            path.quadTo(0,2,54,0);
            path.cubicTo(62,1,65,16,61,23);
            path.lineTo(59,45);
            path.cubicTo(31,49,-29,43,-59,46);
            path.lineTo(-62,20);
            path.quadTo(-61,2,-55,0);
            path.close();
            linear(0,0,0,46,0xffb5c29b,0xffc1cdb1,0xff879c7b,0xffacc09d);
            c.drawPath(path,p);
            plaid(false);
            path.rewind();
            path.moveTo(-58,45);
            path.cubicTo(-29,42,29,48,58,45);
            seam(3.4f);
            return bitmap;
        }

        Bitmap hand(int light,int mid,int edge) {
            shadow(0,6,20,11,0xcb362711);
            shadow(0,6,14,7,0xb537301c);
            path.moveTo(-12,0);
            path.cubicTo(-12,-7,-4,-10,1,-7);
            path.cubicTo(6,-14,12,-10,9,-5);
            path.cubicTo(17,-2,11,9,3,9);
            path.cubicTo(-4,10,-12,7,-12,0);
            path.close();
            paint(Color.WHITE,0);
            p.setShader(new RadialGradient(-3,-5,15,new int[]{light,mid,edge},null,CLAMP));
            c.drawPath(path,p);
            wool(0);
            wool(1.3f);
            path.rewind();path.moveTo(1,-6);path.quadTo(6,-7,9,-4);
            paint(0x6a542f17,1.2f);c.drawPath(path,p);
            for(int i=0;i<2;i++) {
                float x=4+i*3;
                paint(0x6d4c3119,1);
                c.drawLine(x,3-i,x+2,7-i*1.5f,p);
            }
            return bitmap;
        }

        Bitmap heart() {
            path.moveTo(0,10);
            path.cubicTo(-20,-1,-7,-15,0,-6);
            path.cubicTo(7,-15,20,-1,0,10);
            linear(-6,-8,4,8,0xffeda995,0xffd98977,0xffae5f58);
            c.drawPath(path,p);
            wool(0);
            wool(1);
            return bitmap;
        }
    }
}
