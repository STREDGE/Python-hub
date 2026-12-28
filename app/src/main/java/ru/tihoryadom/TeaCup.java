package ru.tihoryadom;

import android.graphics.*;
import java.util.Random;

/** A needle-felted cup in Together's 320 by 210 coordinate system. */
final class TeaCup {
    private static final Bitmap[] mugs=new Bitmap[4];
    private static final int[][] WOOL={
        {0xffd5da81,0xff98a33d,0xff59601e},
        {0xffffdc82,0xffefa33a,0xffae551c},
        {0xffb3b574,0xff898c49,0xff4c5124},
        {0xffe6d79a,0xffbdad68,0xff766437}
    };
    private static final float[] LAP_X={-5,-2,-4,-1};
    private static final float[] LAP_Y={141,151,134,139};
    private final Paint brush=new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Path wisp=new Path();
    private final RectF bounds=new RectF(-36,-12,44,40);

    private static float smooth(float u){
        u=Math.max(0,Math.min(1,u));
        return u*u*(3-2*u);
    }

    void draw(Canvas c,int kind,float x,float y,float phase){
        if(mugs[kind]==null)mugs[kind]=new Felt().make(kind);
        float wave=(float)Math.cos(phase);
        float lift=smooth((.5f-.5f*wave-.055f)/.86f);
        float tip=smooth((lift-.57f)/.43f);

        // Together rotates the character around its base, not its mouth.
        double angle=Math.toRadians(-3+3*wave);
        float cos=(float)Math.cos(angle), sin=(float)Math.sin(angle);
        float lipX=177+(x-177)*cos-(y-196)*sin;
        float lipY=196+(x-177)*sin+(y-196)*cos;
        float arc=4*lift*(1-lift);
        float cx=(x+LAP_X[kind])*(1-lift)+lipX*lift-3.5f*arc;
        float cy=LAP_Y[kind]*(1-lift)+(lipY+4.4f)*lift;
        c.save();
        c.translate(cx,cy);

        // The steam rises vertically even when the cup tilts.
        brush.setStyle(Paint.Style.STROKE);
        brush.setStrokeCap(Paint.Cap.ROUND);
        for(int i=0;i<2;i++){
            float drift=(float)Math.sin(phase*2+2.7*i);
            float sx=-12+i*9, h=19+4*drift+i*5;
            wisp.rewind();wisp.moveTo(sx,0);
            wisp.cubicTo(sx+4*drift,-8,sx-7*drift,-h*.67f,sx-2+2*drift,-h);
            brush.setColor(0xfffffae9);
            brush.setAlpha((int)((95+28*drift)*(1-.91f*lift)));
            brush.setStrokeWidth(1.45f);
            c.drawPath(wisp,brush);
        }
        brush.setAlpha(255);brush.setStyle(Paint.Style.FILL);
        c.rotate(-2*arc-5*tip);
        c.scale(1,1-.08f*tip);
        c.drawBitmap(mugs[kind],null,bounds,brush);
        c.restore();
    }

    // Render once per companion. Fibres and stitches stay still relative to the cup.
    private static final class Felt {
        private static final Shader.TileMode CLAMP=Shader.TileMode.CLAMP;
        private final Bitmap tile=Bitmap.createBitmap(400,260,Bitmap.Config.ARGB_8888);
        private final Canvas c=new Canvas(tile);
        private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Random rng=new Random(4837);

        private void solid(int shade){
            p.setShader(null);p.setColor(shade);p.setStyle(Paint.Style.FILL);
        }
        private void light(float x,float y,float radius,int... shades){
            solid(Color.WHITE);
            p.setShader(new RadialGradient(x,y,radius,shades,null,CLAMP));
        }
        private void shadow(Path shape,float blur,float dy,int shade){
            solid(shade);
            p.setMaskFilter(new BlurMaskFilter(blur,BlurMaskFilter.Blur.NORMAL));
            c.save();c.translate(.8f,dy);c.drawPath(shape,p);c.restore();
            p.setMaskFilter(null);
        }
        private void stroke(Path path,int color,float width){
            solid(color);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(width);
            c.drawPath(path,p);
        }

        private void nap(Path edge){
            PathMeasure contour=new PathMeasure(edge,false);
            float[] xy=new float[2];
            float[] tangent=new float[2];
            p.setStrokeWidth(.17f);
            for(float d=0;d<contour.getLength();d+=.44f){
                contour.getPosTan(d,xy,tangent);
                float t=1.6f*rng.nextFloat()-.8f;
                solid(rng.nextBoolean()?0x82fff7d9:0x583f3522);
                c.drawLine(xy[0],xy[1],xy[0]+tangent[0]*1.4f-t*tangent[1],
                        xy[1]+tangent[1]*1.4f+t*tangent[0],p);
            }
        }

        private void fibres(){
            // Vary direction in small clumps, like tangled strands of carded wool.
            Path curl=new Path();
            p.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP));
            for(int i=0;i<720;i++){
                float x=rng.nextFloat()*67-29, y=rng.nextFloat()*37-6;
                double direction=rng.nextDouble()*6.28;
                for(int j=0;j<4;j++){
                    double a=direction+rng.nextGaussian()*.55;
                    float length=.6f+2.6f*rng.nextFloat();
                    float dx=(float)Math.cos(a)*length, dy=(float)Math.sin(a)*length;
                    float bend=rng.nextFloat()-.5f;
                    float u=x+rng.nextFloat()*2, v=y+rng.nextFloat()*2;
                    curl.rewind();curl.moveTo(u,v);
                    curl.quadTo(u+.5f*dx-bend*dy,v+.5f*dy+bend*dx,u+dx,v+dy);
                    stroke(curl,rng.nextBoolean()?0x52fff8dc:0x412d2518,.14f+.22f*rng.nextFloat());
                }
            }
            p.setXfermode(null);
        }

        private void paw(int[] wool,int side){
            c.save();c.scale(side,1);
            // The mitten folds over the front of the bowl and curls under its side.
            Path paw=new Path();
            paw.moveTo(24,22);
            paw.cubicTo(19,26,10,23,11,19);
            paw.quadTo(10,16,13,15);
            paw.cubicTo(12,13,14,11,18,12);
            paw.cubicTo(25,7,30,17,24,22);paw.close();
            shadow(paw,1.3f,1.4f,0x85423016);
            light(side<0?20:16,13,12,wool);
            c.drawPath(paw,p);nap(paw);
            Path crease=new Path();crease.moveTo(12,16);crease.quadTo(15,15,17,15.8f);
            stroke(crease,0x53432810,.65f);
            crease.rewind();crease.moveTo(11.6f,19);crease.quadTo(14,18.3f,16,19.1f);
            stroke(crease,0x47432810,.55f);
            c.restore();
        }

        private void patch(){
            Path heart=new Path();
            heart.moveTo(0,12);
            heart.cubicTo(5,5,12,13,6,19);
            heart.quadTo(3,22,0,23.5f);
            heart.quadTo(-4,21,-6,19);
            heart.cubicTo(-12,13,-5,5,0,12);heart.close();
            shadow(heart,1,.85f,0x96273320);
            light(-3,12,13,0xfffffbe9,0xffffefd3,0xffd7b78a);
            c.drawPath(heart,p);nap(heart);
            c.save();c.scale(.81f,.81f,0,16);
            p.setPathEffect(new DashPathEffect(new float[]{1.1f,1.1f},0));
            stroke(heart,0x91b89565,.47f);p.setPathEffect(null);c.restore();
        }

        Bitmap make(int kind){
            c.scale(5,5);c.translate(36,12);
            p.setStrokeCap(Paint.Cap.ROUND);
            Path handle=new Path();
            handle.moveTo(18,6);handle.cubicTo(38,-6,41,20,20,21);
            stroke(handle,0xff465949,6.6f);
            stroke(handle,0xff809985,5);
            c.save();c.translate(-.5f,-1);stroke(handle,0xffabc0a5,2.1f);c.restore();

            Path bowl=new Path();bowl.moveTo(-22,0);
            bowl.cubicTo(-22,19,-18,27,-10,28);
            bowl.quadTo(0,30,10,28);
            bowl.cubicTo(18,27,22,19,22,0);
            bowl.cubicTo(22,-7.6f,-22,-7.6f,-22,0);bowl.close();
            shadow(bowl,2.3f,2.1f,0x8747321f);
            light(-12,6,37,0xffc7d7b6,0xff9fbaa3,0xff7c9a83,0xff4b6859);
            c.drawPath(bowl,p);nap(bowl);
            c.save();c.clipPath(bowl);
            solid(Color.WHITE);
            p.setShader(new LinearGradient(0,3,0,29,
                new int[]{0x45233121,0x00233121,0x00233121,0x86302318},
                new float[]{0,.17f,.61f,1},CLAMP));
            c.drawRect(-23,0,23,30,p);c.restore();

            // Rolled felt rim, dark inner wall, then the still amber surface.
            Path rim=new Path();
            rim.addOval(-22.5f,-5.7f,22.5f,6.4f,Path.Direction.CW);
            shadow(rim,.8f,.9f,0x7541331f);
            light(-10,-4,36,0xffe1e6c6,0xffb4c8ad,0xff78957d);
            c.drawPath(rim,p);nap(rim);
            patch();
            paw(WOOL[kind],-1);paw(WOOL[kind],1);
            fibres();
            light(9,4,30,0xff9b865d,0xff615336,0xff343b28);
            c.drawOval(-19.6f,-4.1f,19.6f,4.4f,p);
            light(6,5,22,0xffdc9343,0xffb96523,0xff723518);
            c.drawOval(-18.9f,-2.1f,18.9f,4.3f,p);
            solid(0xabffdb99);c.drawOval(-13,-.7f,-5,.45f,p);
            c.drawCircle(-3,.5f,.56f,p);
            solid(0x82fff1c7);c.drawOval(9,1,13,1.75f,p);
            return tile;
        }
    }
}
