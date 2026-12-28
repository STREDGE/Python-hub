package ru.tihoryadom;

import android.graphics.*;
import java.util.Random;

/** Original paper-and-gouache motifs. A board is painted only when its round changes. */
final class Motifs {
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Canvas c;
    private static final int CREAM=0xfffff5df, DARK=0xff593f34;
    private static final int[] EDGE={0xffac5347,0xffbc8a32,0xffae5f89,0xff477d59,0xff998973,0xff4d769d};
    private int color,edge;

    private Motifs(Canvas c){this.c=c;p.setStrokeJoin(Paint.Join.ROUND);p.setStrokeCap(Paint.Cap.ROUND);}

    private void fill(int ink){p.setColor(ink);p.setStyle(Paint.Style.FILL);}
    private void line(int ink,float width){p.setColor(ink);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(width);}
    private void solid(Path path,int ink,int rim,float width){
        fill(ink);c.drawPath(path,p);
        line(rim,width);c.drawPath(path,p);
    }
    private void dot(float x,float y,float radius,int ink){fill(ink);c.drawCircle(x,y,radius,p);}
    private void oval(float l,float t,float r,float b,int ink){fill(ink);c.drawOval(l,t,r,b,p);}
    private void arc(float x,float y,float midX,float midY,float endX,float endY,int ink,float w){
        Path path=new Path();
        path.moveTo(x,y);path.quadTo(midX,midY,endX,endY);
        line(ink,w);c.drawPath(path,p);
    }
    private void face(float y){
        oval(-9,y-3,-5,y+2,DARK);oval(5,y-3,9,y+2,DARK);
        dot(-7.3f,y-1.6f,.68f,CREAM);dot(6.7f,y-1.6f,.68f,CREAM);
        oval(-14,y+3,-8,y+6,0x55cb6057);oval(8,y+3,14,y+6,0x55cb6057);
        arc(-3,y+3,0,y+7,3,y+3,DARK,1.35f);
    }

    private void square(){
        Path path=new Path();
        path.moveTo(-38,-35);
        path.quadTo(-38,-39,-31,-38);
        path.cubicTo(-18,-37,10,-39,33,-38);
        path.quadTo(39,-38,38,-32);
        path.cubicTo(37,-16,39,12,38,33);
        path.quadTo(38,39,31,38);
        path.cubicTo(12,37,-12,39,-34,38);
        path.quadTo(-39,38,-38,33);
        path.cubicTo(-37,5,-39,-15,-38,-35);
        path.close();
        solid(path,color,edge,.85f);
        c.save();c.clipPath(path);
        for(int i=0;i<6;i++)arc(-35,-29+i*10,8,-35+i*10,36,-32+i*10,0x09ffffff,4+i);
        arc(-39,37,8,35,38,36,0x12000000,3);
        c.restore();
    }

    private void bow(){
        for(int s:new int[]{-1,1}){
            c.save();c.scale(s,1);
            Path tail=new Path();
            tail.moveTo(0,0);tail.quadTo(11,2,26,21);tail.lineTo(16,21);
            tail.lineTo(13,31);tail.quadTo(2,18,-2,3);tail.close();
            solid(tail,color,edge,1.8f);
            arc(6,7,10,14,15,17,0x43834d32,2);
            Path loop=new Path();
            loop.moveTo(0,-4);loop.cubicTo(18,-29,32,-31,32,-13);
            loop.cubicTo(38,13,28,21,0,3);loop.close();
            solid(loop,color,edge,1.8f);
            arc(6,-6,26,-16,28,-6,0x56fff8d9,3);
            arc(7,1,19,-4,24,3,edge,1.4f);
            c.restore();
        }
        fill(color);c.drawRoundRect(-7,-8,7,7,5,5,p);
        line(edge,1.6f);c.drawRoundRect(-7,-8,7,7,5,5,p);
        arc(-3,-4,-1,-5,2,-4,0x8cfff9dc,2);
    }

    private void bumblebee(Random random){
        c.rotate(random.nextFloat()*18-9);
        if(random.nextBoolean())c.scale(-1,1);
        // Two pale wings, joined behind the body.
        Path wing=new Path();
        wing.moveTo(-2,-4);
        wing.cubicTo(-17,-8,-30,-24,-19,-29);
        wing.cubicTo(-8,-34,-2,-18,-2,-4);
        wing.close();
        solid(wing,0xffd5e7e4,0xff776450,1.55f);
        arc(-19,-24,-13,-23,-7,-13,0xfffcfaea,2.4f);
        wing.rewind();
        wing.moveTo(-5,-5);
        wing.cubicTo(-6,-19,0,-36,10,-30);
        wing.cubicTo(20,-24,8,-11,-5,-5);
        wing.close();
        solid(wing,0xffe6f4ee,0xff776450,1.55f);
        arc(2,-17,9,-21,8,-26,0xfffffef2,2.5f);

        // Tucked feet, tufted tail and curled feelers.
        arc(-11,20,-13,28,-19,26,DARK,2.4f);
        arc(6,21,6,28,2,29,DARK,2.4f);
        arc(-25,7,-29,9,-33,6,DARK,3.8f);
        arc(14,-4,13,-13,18,-17,DARK,1.8f);dot(18,-17,2.3f,DARK);
        arc(21,0,23,-12,29,-11,DARK,1.8f);dot(29,-11,2.3f,DARK);

        Path body=new Path();
        body.addOval(-28,-10,28,25,Path.Direction.CW);
        solid(body,0xfff3b443,DARK,1.8f);
        c.save();c.clipPath(body);
        oval(-28,-13,29,19,0xffffd260);
        arc(-15,-11,-25,7,-14,26,DARK,7.4f);
        arc(0,-12,-9,7,0,27,DARK,8.5f);
        arc(-25,11,-9,31,26,13,0x35642d21,5);
        arc(-14,-3,-12,-5,-8,-5,0xb7fff7cc,2.4f);
        oval(3,-4,25,17,0x65ffe895);
        c.restore();
        c.translate(14,7);
        c.scale(.83f,.88f);
        face(0);
    }

    private void star(){
        Path path=new Path();
        for(int i=0;i<10;i++){
            double angle=Math.PI*i/5-Math.PI/2;
            int r=i%2==0?39:21;
            float x=(float)Math.cos(angle)*r,y=(float)Math.sin(angle)*r+2;
            if(i==0)path.moveTo(x,y);else path.lineTo(x,y);
        }
        path.close();
        p.setPathEffect(new CornerPathEffect(7));
        solid(path,color,edge,1.7f);
        p.setPathEffect(null);
        arc(-25,-6,-12,-6,-10,-10,0x9fffffe7,2.4f);
        arc(-8,-14,-5,-22,-2,-25,0x90fffce2,2.2f);
        face(2);
    }

    private void flower(){
        Path petal=new Path();
        petal.moveTo(-7,-9);petal.cubicTo(-21,-37,21,-37,7,-9);
        petal.quadTo(0,0,-7,-9);
        for(int i=0;i<7;i++){
            c.save();c.rotate(i*360f/7);
            solid(petal,color,edge,1.4f);
            arc(-5,-21,-4,-25,-1,-26,0x9ffff8ea,1.8f);
            arc(0,-16,1,-12,0,-9,0x3e74442a,1.5f);
            c.restore();
        }
        dot(0,0,12,edge);dot(0,0,10.6f,0xfff0cc83);
        dot(-3,-3,2.5f,0xfffbe1a6);
        for(int i=0;i<8;i++){
            c.rotate(45);dot(0,-7,1,0xffb88942);
        }
    }

    private void butterfly(){
        for(int s:new int[]{-1,1}){
            c.save();c.scale(s,1);
            Path wing=new Path();
            wing.moveTo(1,-5);
            wing.cubicTo(18,-35,39,-31,30,-5);
            wing.quadTo(28,0,20,3);
            wing.cubicTo(38,8,17,39,7,22);
            wing.quadTo(2,17,1,5);
            wing.close();
            solid(wing,color,edge,1.9f);
            arc(4,4,10,2,19,3,edge,1.25f);
            arc(7,-5,11,-14,22,-18,0x90fff9df,2.8f);
            oval(10,8,17,16,0x78ffffff);
            dot(24,-10,2.5f,edge);dot(19,-5,1.7f,edge);
            arc(0,-7,2,-19,8,-21,DARK,1.25f);dot(8,-21,1.65f,DARK);
            c.restore();
        }
        oval(-3,-7,3,17,DARK);dot(0,-8,4,DARK);
        dot(-1,-9,1,0xffeed9af);
    }

    private void paint(int scene,int shade,Random random){
        color=ColoringPage.COLORS[shade];edge=EDGE[shade];
        if(scene!=0)c.rotate(random.nextFloat()*24-12);
        else c.rotate(random.nextInt(4)*90);
        switch(scene){
            case 0 -> square();
            case 1 -> bow();
            case 2 -> star();
            case 3 -> flower();
            case 4 -> butterfly();
            default -> throw new IllegalArgumentException("Unknown motif");
        }
    }

    // Subtle flecks sit on the paper, independent of shape and target colour.
    private void grain(){
        Bitmap grain=Bitmap.createBitmap(128,128,Bitmap.Config.ARGB_8888);
        Random seed=new Random(825);
        int[] pixels=new int[128*128];
        for(int i=0;i<pixels.length;i++)pixels[i]=
            (seed.nextInt(25)<<24)|(seed.nextBoolean()?0x0052361f:0x00fff7dc);
        grain.setPixels(pixels,0,128,0,0,128,128);
        p.setShader(new BitmapShader(grain,Shader.TileMode.REPEAT,Shader.TileMode.REPEAT));
        fill(Color.WHITE);c.drawRect(0,0,400,400,p);
        p.setShader(null);
    }

    static Bitmap render(int scene,int[] colors,boolean[] bees,Random random){
        Bitmap picture=Bitmap.createBitmap(1000,1000,Bitmap.Config.ARGB_8888);
        Canvas c=new Canvas(picture);c.scale(2.5f,2.5f);
        Motifs m=new Motifs(c);
        Path paper=new Path();
        paper.addRoundRect(0,0,400,400,21,21,Path.Direction.CW);
        c.clipPath(paper);
        c.drawColor(scene==0?0xffefe3cb:0xfff7efdb);
        for(int i=0;i<colors.length;i++){
            c.save();
            c.translate(40+i%5*80,40+i/5*80);
            if(scene==1 && bees[i])m.bumblebee(random);
            else m.paint(scene,colors[i],random);
            c.restore();
        }
        m.grain();
        return picture;
    }

}
