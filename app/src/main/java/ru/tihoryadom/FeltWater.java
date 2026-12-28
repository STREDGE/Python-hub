package ru.tihoryadom;

import android.graphics.*;
import java.util.Random;

/** Felt props in the same 320 by 210 coordinate system as Together. */
final class FeltWater {
    private static final Shader.TileMode CLAMP=Shader.TileMode.CLAMP;
    private static final float TAU=6.2831853f;
    private static final float[] HEIGHT={910,910,890,805};

    private static Shader band(float l,float t,float r,float b,int... colors){
        return new LinearGradient(l,t,r,b,colors,null,CLAMP);
    }
    private static Shader round(float x,float y,float radius,int... colors){
        return new RadialGradient(x,y,radius,colors,null,CLAMP);
    }
    private static final class Yarn {
        final Shader limb,hand,thumb;
        Yarn(int lit,int base,int mid,int shade){
            limb=band(0,-8,0,8,mid,lit,base,mid,shade);
            hand=round(-5,-4,16,lit,base,mid,shade);
            thumb=round(-1,-9,8,lit,base,mid,shade);
        }
    }
    private static final Yarn LEAF=new Yarn(0xffcfdb89,0xff9cae53,0xff74883c,0xff405221);
    private static final Yarn EMBER=new Yarn(0xffffd681,0xfff6a339,0xffcf6425,0xff943b1e);
    private static final Yarn SAND=new Yarn(0xffffe2a2,0xffe3ba77,0xffb58447,0xff875332);
    private static final Yarn[] COLORS={LEAF,EMBER,LEAF,SAND};
    private static final Shader CONTACT=round(0,0,1,0x96422c1e,0x52422c1e,0x00422c1e);
    private static final Shader HEAT=round(0,0,1,0xe5ffdd82,0x80ffa33d,0x00ff922c);
    private static final Shader STREAM=band(122,0,138,0,0xff3983a5,0xff93d8e6,0xffd0f7f5,0xff6ec8e1,0xff438cad);
    private static final Shader BEAD=round(-1,-1,6,0xffeffffc,0xff81d5e5,0xff3690b7);
    // The cached layers are supersampled at 3x. Use scene units regardless of bitmap density.
    private static final RectF MAT=new RectF(50,166,270,204);
    private static final RectF SINK=new RectF(40,46,225,204);
    private static final Paint BITMAP=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path=new Path();

    FeltWater(){
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
    }

    // One deterministic tile shared by every scene. Fibres stay in the local
    // coordinates of the fabric even when the arm bends or a hand slides.
    private static final class Nap {
        static final Shader TILE=make();
        static Shader make(){
            Bitmap tile=Bitmap.createBitmap(144,144,Bitmap.Config.ARGB_8888);
            Canvas c=new Canvas(tile);
            Paint thread=new Paint(Paint.ANTI_ALIAS_FLAG);
            thread.setStrokeCap(Paint.Cap.ROUND);
            Random rng=new Random(7345);
            for(int i=0;i<2600;i++){
                float x=rng.nextFloat()*144,y=rng.nextFloat()*144;
                float dx=rng.nextFloat()*9-4.5f,dy=rng.nextFloat()*9-4.5f;
                thread.setColor(rng.nextBoolean()?0x28fffbe5:0x20332112);
                thread.setStrokeWidth(.6f+rng.nextFloat()*1.7f);
                c.drawLine(x,y,x+dx,y+dy,thread);
                if(x<5 || x>139)c.drawLine(x+(x<5?144:-144),y,x+dx+(x<5?144:-144),y+dy,thread);
                if(y<5 || y>139)c.drawLine(x,y+(y<5?144:-144),x+dx,y+dy+(y<5?144:-144),thread);
            }
            BitmapShader tileShader=new BitmapShader(tile,Shader.TileMode.REPEAT,Shader.TileMode.REPEAT);
            Matrix m=new Matrix();m.setScale(.39f,.39f);tileShader.setLocalMatrix(m);
            return tileShader;
        }
    }

    private void ink(int color,float width){
        p.setShader(null);p.setColor(color);
        p.setStyle(width>0?Paint.Style.STROKE:Paint.Style.FILL);
        if(width>0)p.setStrokeWidth(width);
    }
    private void fabric(Canvas c,Shader shade,float width){
        ink(Color.WHITE,width);p.setShader(shade);c.drawPath(path,p);
        p.setShader(Nap.TILE);c.drawPath(path,p);
    }
    private void ball(Canvas c,float x,float y,float w,float h,Shader shade){
        path.rewind();path.addOval(x-w,y-h,x+w,y+h,Path.Direction.CW);
        fabric(c,shade,0);
    }
    private void halo(Canvas c,float x,float y,float w,float h,Shader shade){
        c.save();c.translate(x,y);c.scale(w,h);
        ink(Color.WHITE,0);p.setShader(shade);c.drawCircle(0,0,1,p);c.restore();
    }
    private void arc(Canvas c,float x,float y,float a,float b,float ex,float ey,int color,float weight){
        path.rewind();path.moveTo(x,y);path.quadTo(a,b,ex,ey);
        ink(color,weight);c.drawPath(path,p);
    }

    // The still parts are rasterized once at 3x, only on the first visit.
    private static final class Basin {
        static final Bitmap IMAGE=new FeltWater().makeSink();
    }
    private static final class Cushion {
        static final Bitmap IMAGE=new FeltWater().makeMat();
    }

    private Bitmap makeMat(){
        Bitmap mat=Bitmap.createBitmap(660,114,Bitmap.Config.ARGB_8888);
        mat.setDensity(Bitmap.DENSITY_NONE);
        Canvas c=new Canvas(mat);c.scale(3,3);c.translate(-50,-166);
        halo(c,161,197,110,7,CONTACT);
        path.rewind();path.moveTo(57,182);
        path.cubicTo(58,170,262,170,263,182);
        path.quadTo(265,192,257,194);
        path.cubicTo(220,201,101,201,63,194);
        path.quadTo(56,192,57,182);
        fabric(c,band(0,182,0,199,0xff785031,0xffc28a4b,0xff966337,0xff5d432e),0);
        ball(c,160,182,103,10,round(136,161,123,0xfff8dda0,0xffdfb06c,0xffb4814b));
        for(int i=0;i<27;i++){
            float x=63+i*7.3f,dx=(x-160)/100;
            float y=194-6*dx*dx;
            arc(c,x,y,x+.7f,y-2,x+2,y-2.6f,0x8045271a,1.9f);
            arc(c,x,y-.5f,x+.7f,y-2.5f,x+2,y-3,0xfff6d692,1.15f);
        }
        // Ribbed rows three-dimensionally follow the top of the cushion.
        for(int row=0;row<3;row++){
            float cx=160,rx=90-row*6,ry=7-row*1.35f;
            ink(0x66fff1c6,1.2f);c.drawOval(cx-rx,182-ry,cx+rx,182+ry,p);
            ink(0x449a6538,.8f);c.drawOval(cx-rx,183-ry,cx+rx,183+ry,p);
        }
        return mat;
    }

    void standing(Canvas c,MainActivity a,int kind,float phase,int emotion){
        c.drawBitmap(Cushion.IMAGE,null,MAT,BITMAP);
        // CompanionArt's local floor lies 35 source pixels above the frame
        // bottom. Align it with the cushion, leaving both original feet intact.
        float scale=Math.min(168f/776f,176f/HEIGHT[kind]);
        float floor=88+scale*(HEIGHT[kind]*.5f-35);
        float contact=182;
        halo(c,160,contact,kind==3?77:48,6,CONTACT);
        if(kind==0 || kind==2){
            halo(c,kind==0?151:157,contact+1,14,3.8f,CONTACT);
            halo(c,177,contact+1,14,3.8f,CONTACT);
        }
        c.save();c.translate(76,contact-floor);
        a.art.get(kind).draw(c,168,176,phase,emotion);
        c.restore();
    }

    private Bitmap makeSink(){
        Bitmap sink=Bitmap.createBitmap(555,474,Bitmap.Config.ARGB_8888);
        sink.setDensity(Bitmap.DENSITY_NONE);
        Canvas c=new Canvas(sink);c.scale(3,3);c.translate(-40,-46);
        halo(c,129,197,86,7,CONTACT);
        // Teal wool bowl, a rolled cream rim and an inset pool.
        path.rewind();path.moveTo(44,165);path.lineTo(217,165);
        path.cubicTo(209,195,181,199,131,199);
        path.cubicTo(77,199,52,194,44,165);
        fabric(c,band(0,168,0,199,0xff345951,0xff7caba2,0xff9bc2b3,0xff71988d,0xff43655e),0);
        arc(c,60,182,72,194,115,194,0x78fff3cf,1.7f);
        for(int i=0;i<19;i++){
            float x=61+i*7.6f, z=(x-130)/75,y=186-6*z*z;
            arc(c,x-1,y-2,x+1,y+1,x+3,y-2,0x9d46736a,1.5f);
            arc(c,x-1,y-3,x+1,y,x+3,y-3,0xb7e8ebcd,1.2f);
        }
        ball(c,130,165,87,14,band(0,151,0,179,0xfffff6dc,0xffcabfa5,0xfffff5d6,0xffae9f83));
        ball(c,130,164,79,10,band(0,154,0,174,0xff335b5e,0xff71b3bb,0xffb2ded6));
        arc(c,79,169,121,176,152,171,0xace2f7ed,1.7f);
        halo(c,68,164,20,6,CONTACT);
        // Shaded, padded neck with an embroidered seam and a blue valve.
        Shader steel=band(55,0,76,0,0xff516469,0xffb7cecd,0xff9aaeaa,0xff486063);
        path.rewind();path.moveTo(65,154);path.lineTo(65,88);
        path.cubicTo(65,49,130,47,130,80);
        ink(0xff445556,21);c.drawPath(path,p);
        fabric(c,steel,18);
        path.rewind();path.moveTo(65,88);path.cubicTo(65,49,130,47,130,80);
        fabric(c,band(0,50,0,85,0xff647475,0xffcfdfdc,0xff8ca09e,0xff506567),18);
        path.rewind();path.moveTo(61,148);path.lineTo(61,88);
        path.cubicTo(60,48,125,47,125,78);
        ink(0x87fffdea,2.4f);c.drawPath(path,p);
        path.rewind();path.addRoundRect(49,149,81,163,6,6,Path.Direction.CW);
        fabric(c,band(49,0,81,0,0xff536869,0xffcfded5,0xff869e98,0xff506261),0);
        ball(c,65,112,14,14,round(61,106,20,0xffedefde,0xff93a7a5,0xff405256));
        ball(c,65,111,9,9,round(62,107,13,0xffb5eeed,0xff4793b2,0xff154862));
        arc(c,61,111,61,108,65,107,0xdafffdee,1.5f);
        path.rewind();path.addRoundRect(117,76,143,89,5,5,Path.Direction.CW);
        fabric(c,band(117,0,143,0,0xff4c6267,0xffb6cdca,0xff859b98,0xff485c5d),0);
        ball(c,130,88,11,2.5f,band(0,86,0,90,0xff294650,0xff78918d));
        return sink;
    }

    private void sleeve(Canvas c,Yarn wool,float x,float y,float endX,float endY){
        float dx=endX-x,dy=endY-y;
        c.save();c.translate(x,y);
        float angle=(float)Math.toDegrees(Math.atan2(dy,dx));
        c.rotate(angle);
        // Keep the lit edge on top when the arm points left.
        if(dx<0)c.scale(1,-1);
        path.rewind();path.moveTo(0,0);path.lineTo((float)Math.hypot(dx,dy),0);
        ink(0x4a452810,17);c.drawPath(path,p);
        fabric(c,wool.limb,15);
        c.restore();
    }

    private void hand(Canvas c,Yarn wool,float x,float y,float angle,int flip){
        c.save();c.translate(x,y);c.rotate(angle);c.scale(1,flip);
        halo(c,1,3,18,9,CONTACT);
        path.rewind();path.moveTo(11,-5);
        path.cubicTo(2,-7,-4,-4,-11,-8);
        path.cubicTo(-18,-12,-20,-2,-13,3);
        path.cubicTo(-8,8,7,10,12,5);
        path.quadTo(15,0,11,-5);
        fabric(c,wool.hand,0);
        arc(c,-15,-4,-12,1,-7,1,0x684d4024,1.1f);
        arc(c,-14,-5,-11,-1,-8,0,0x7afff4ce,1);
        ball(c,1,-5,6.6f,4.8f,wool.thumb);
        arc(c,-3,-7,-1,-9,2,-8,0x77fff2b7,1.2f);
        c.restore();
    }

    private void drop(Canvas c,float x,float y,float size){
        c.save();c.translate(x,y);c.scale(size,size);
        path.rewind();path.moveTo(0,-6);
        path.cubicTo(-1,-3,-5,1,-3,4);
        path.cubicTo(0,8,7,5,0,-6);
        fabric(c,BEAD,0);
        arc(c,-1,0,-2,2,0,3,0xcefbfffa,1.3f);
        c.restore();
    }

    void water(Canvas c,int kind,float x,float phase){
        c.drawBitmap(Basin.IMAGE,null,SINK,BITMAP);
        float drift=3*(float)Math.sin(phase), y=138+2*(float)Math.sin(phase*2);
        // Rotate both shoulders around the same pivot as the felt photograph.
        float tilt=(float)Math.toRadians(-6+2*Math.sin(phase));
        float cos=(float)Math.cos(tilt),sin=(float)Math.sin(tilt);
        float pivot=196+2*(float)Math.cos(phase);
        float wide=kind==2?17:kind==3?24:35;
        float rise=kind==1?47:kind==2?51:65;
        float base=x+rise*sin-(kind==3?19:0);
        float top=pivot-rise*cos;
        Yarn wool=COLORS[kind];
        float far=137+drift,near=128-drift;
        // The far arm disappears into the body. The near elbow covers the
        // existing hanging mitten, then bends back towards the spout.
        float elbowX=base-wide*cos-2, elbowY=top-wide*sin+14;
        sleeve(c,wool,base-wide*cos+6,top-wide*sin,elbowX,elbowY);
        sleeve(c,wool,elbowX,elbowY,far+9,y-1);
        hand(c,wool,far,y,-5,1);
        float joint=x+(kind==2?15:kind==3?11:37);
        sleeve(c,wool,base+wide*cos,top+wide*sin,joint,154+drift);
        sleeve(c,wool,joint,154+drift,near+9,y+13);
        hand(c,wool,near,y+12,7,1);

        // Falling highlights and splashes follow the moving palms.
        path.rewind();path.moveTo(121,88);path.quadTo(124,112,123,y-1);
        path.quadTo(130,y+4,137,y-1);path.quadTo(136,114,139,88);
        path.close();fabric(c,STREAM,0);
        float flow=phase/TAU;
        for(int i=0;i<5;i++){
            float v=(flow*10+i*.2f)%1,ty=90+v*(y-99);
            float sx=125+(i%3)*4;
            arc(c,sx,ty,sx-.6f,ty+3,sx,ty+7,0xb7f3fffe,1.7f);
        }
        arc(c,118,y-1,132,y+6,143,y-2,0xff6abdd3,4);
        arc(c,118,y-2,132,y+4,142,y-3,0xffdbfffb,1.6f);
        for(int side=-1;side<=1;side+=2){
            for(int i=0;i<3;i++){
                float f=(flow*5+i/3f+(side+1)*.08f)%1;
                float px=130+side*(8+20*f);
                drop(c,px,y-2-56*f*(1-f)+27*f*f,.75f-.27f*f);
            }
            float w=(flow*4+.1f*side+1)%1;
            float center=130+side*28;
            arc(c,center-13*w,167,center,172,center+13*w,167,0xffe4faf4,1.8f);
        }
    }

    void warm(Canvas c,int kind,float x,float phase){
        Yarn wool=COLORS[kind];
        float wave=(float)Math.sin(4*phase);
        float reach=kind==2?21:kind==3?35:39;
        float shoulder=kind==1?149:kind==2?146:135;
        float center=x-(kind==3?22:0);
        halo(c,center,157,48+3*wave,43,HEAT);
        for(int side=-1;side<=1;side+=2){
            float y=161+side*5*wave;
            float elbow=center+side*(reach+1);
            sleeve(c,wool,center+side*reach,shoulder,elbow,161);
            sleeve(c,wool,elbow,161,center+side*7,y+9);
        }
        for(int side=-1;side<=1;side+=2){
            float y=161+side*5*wave;
            hand(c,wool,center+side*6.2f,y,90,side);
            float u=center+side*21;
            float h=wave*side;
            arc(c,u,154+h,u+side*5,149,u,144+h,0xb4bd5f25,2.6f);
            arc(c,u,144+h,u-side*4,139,u,135+h,0xbcec953f,2.6f);
            arc(c,u-1,153+h,u-1+side*5,149,u-1,144+h,0xc7ffe4a3,1);
        }
    }
}
