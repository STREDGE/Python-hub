package ru.tihoryadom;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;

import java.util.Random;

/** A sunlit conservatory in 360 x 320 scene coordinates. The daisy portraits come from the companion artwork. */
final class Conservatory {
    private static final int IVORY = 0xfffff4d8, WHITE = 0xfffffef2;
    private static final int DARK = 0xff244f42;
    private static final Shader.TileMode CLAMP = Shader.TileMode.CLAMP;
    private static final int[][] GREENS = {
        {0xff183f39, 0xff367355, 0xff86ac58, 0xffced87d},
        {0xff1f4940, 0xff48794c, 0xff9aa94f, 0xffd8da85},
        {0xff29573f, 0xff609345, 0xffb3c352, 0xffe6e492},
        {0xff204942, 0xff476e49, 0xff959f51, 0xffcbd179}
    };
    private static final int[][] GLAZE = {
        {0xff988369, 0xfff6dfb8, 0xffffffec, 0xffd6d3bc, 0xff918f82},
        {0xff224844, 0xff42756c, 0xff7fafa0, 0xff498677, 0xff1d4c47},
        {0xff8e452c, 0xffd17748, 0xfff9ad72, 0xffcf6e43, 0xff8b3e2d}
    };

    // Cache the still layers only. No view or activity is kept between visits.
    private static Bitmap background;
    private static final Bitmap[] plants = new Bitmap[3];
    private static final int[] cachedCare = {-1,-1,-1};
    private final Canvas c;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Path path = new Path();
    private final RectF rect = new RectF();

    private Conservatory(Canvas canvas) {
        c = canvas;
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
    }

    static void draw(Canvas c, CompanionArt daisy, int garden, int selected, int action, float phase) {
        Conservatory art = new Conservatory(c);
        if (background == null) {
            Bitmap pane = Bitmap.createBitmap(900, 800, Bitmap.Config.ARGB_8888);
            Canvas bg = new Canvas(pane);
            bg.scale(2.5f, 2.5f);
            new Conservatory(bg).window();
            background = pane;
        }
        art.image(background,0,0,360,320);
        for (int j=0; j<3; j++) {
            int mask = (garden >> (3*j)) & 7;
            boolean chosen = j == selected;
            boolean moving = chosen && action >= 0 && phase < 1;
            c.save();
            c.translate(68+112*j,0);
            if (chosen) {
                art.glow(0,168,92,0x85fff7ae);
                art.oval(0,249,51,10,0x9dfff9c9);
                art.oval(0,250,47,7,0xff60815a);
            }
            if (plants[j] == null || cachedCare[j] != mask) {
                Bitmap layer = Bitmap.createBitmap(336,660,Bitmap.Config.ARGB_8888);
                Canvas pc = new Canvas(layer);
                pc.scale(3,3);
                pc.translate(56,-40);
                new Conservatory(pc).plant(j,mask);
                plants[j] = layer;
                cachedCare[j] = mask;
            }
            art.image(plants[j],-56,40,56,260);
            art.bloom(daisy,j,mask,moving ? phase : 1f);
            if (moving) art.care(action,phase);
            art.badge(mask,chosen,action<0 ? phase : 1);
            c.restore();
        }
    }

    private void image(Bitmap b, float l, float t, float r, float bot) {
        rect.set(l,t,r,bot);
        fill(WHITE);
        c.drawBitmap(b,null,rect,p);
    }

    private void fill(int color) {
        p.setShader(null);
        p.setStyle(Paint.Style.FILL);
        p.setColor(color);
    }

    private void wash(float x,float y,float u,float v,int... colors) {
        fill(WHITE);
        p.setShader(new LinearGradient(x,y,u,v,colors,null,CLAMP));
    }

    private void glow(float x,float y,float radius,int color) {
        fill(WHITE);
        p.setShader(new RadialGradient(x,y,radius,color,color&0xffffff,CLAMP));
        c.drawCircle(x,y,radius,p);
    }

    private void outline(float width,int color) {
        fill(color);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(width);
    }

    private void oval(float x,float y,float rx,float ry,int color) {
        fill(color);
        c.drawOval(x-rx,y-ry,x+rx,y+ry,p);
    }

    private void disc(float x,float y,float r,int color) {
        fill(color);
        c.drawCircle(x,y,r,p);
    }

    private void box(float l,float t,float r,float b,float corner,int color) {
        fill(color);
        c.drawRoundRect(l,t,r,b,corner,corner,p);
    }

    private void line(float x,float y,float u,float v,float width,int color) {
        outline(width,color);
        c.drawLine(x,y,u,v,p);
    }

    private void start(float x,float y) {
        path.rewind();
        path.moveTo(x,y);
    }

    private void stroke(float width,int color) {
        outline(width,color);
        c.drawPath(path,p);
    }

    private void solid(int color) {
        fill(color);
        c.drawPath(path,p);
    }

    private void bend(float x,float y,float u,float v,float endX,float endY,float width,int color) {
        start(x,y);
        path.quadTo(u,v,endX,endY);
        stroke(width,color);
    }

    private static float sin(double radians) {
        return (float)Math.sin(radians);
    }

    private void glint(float x,float y,float r) {
        glow(x,y,r*1.8f,0x99fff3ae);
        oval(x,y,r,r*.15f,WHITE);
        oval(x,y,r*.16f,r*1.23f,WHITE);
    }

    private void window() {
        Random random = new Random(747);
        wash(0,0,0,218,0xff89bdba,0xffffedb9,0xffb1c19b);
        c.drawRect(0,0,360,320,p);
        glow(235,62,107,0xfffffaa8);
        disc(235,62,19,0xfffffae0);
        // Hazy hills behind layers of hedges, slender conifers and garden flowers.
        start(0,126);
        path.cubicTo(105,54,151,140,239,94);
        path.quadTo(317,65,360,95);
        path.lineTo(360,215);path.lineTo(0,215);path.close();
        solid(0xff9bb5a1);
        for (int row=0;row<3;row++) {
            int base=112+row*25;
            for (int j=0;j<57;j++) {
                int x=random.nextInt(370)-5;
                float y=base+sin(x*.058+row)*9+random.nextInt(16);
                int green=row==0 ? 0xff8da889 : row==1 ? 0xff71936e : 0xff517a5d;
                oval(x,y,14+random.nextInt(14),12+random.nextInt(13),green);
                if (j%10==0) oval(x,y-12,7,29,green);
                disc(x-3,y-9,8,0x368faf6e);
            }
            box(0,base+16,360,216,0,row==2?0xff416955:0xff7d9877);
        }
        for (int j=0;j<106;j++) {
            int x=random.nextInt(360), y=126+random.nextInt(74);
            disc(x,y,1+random.nextFloat()*3,j%3==0?0x72fff4ac:0x50ffc6a5);
        }
        glow(217,85,134,0x9bfff2bf);
        // Curved timber frame, fanlight and reflected bands on the glass.
        start(4,214);path.lineTo(4,110);
        path.cubicTo(4,-32,356,-32,356,110);path.lineTo(356,214);
        stroke(23,0xff475e47);
        stroke(16,0xffa17748);
        stroke(11,0xffe5b975);
        stroke(5,0xffffdfa1);
        for (int k=-3;k<=3;k++) {
            float x=180+sin(k*.39)*173;
            float y=110-106*sin(1.5708+k*.39);
            line(180,88,x,y,5,0xff896742);
            line(180,86,x,y,2.2f,0xffffefb8);
        }
        for (int k=0;k<2;k++) {
            int x=123+k*114;
            line(x,87,x,215,8,0xff936f4c);
            line(x-1,86,x-1,212,5,0xffffde9d);
            line(x-3,88,x-3,212,1.3f,0xfffff0b5);
        }
        line(6,87,354,87,10,0xff896647);
        line(6,85,354,85,7,0xffe9bd7a);
        line(7,82,353,82,2,IVORY);
        c.save(); c.rotate(22,229,50);
        box(224,-33,242,196,0,0x2ffffff6);
        box(247,-30,252,205,0,0x34ffffef);
        c.restore();
        glow(235,63,86,0xbaffeba3);
        glow(235,63,40,0xbafffcd8);
        for (int side : new int[]{1,-1}) {
            c.save();
            if (side<0) {c.translate(360,0);c.scale(-1,1);}
            for (int i=0;i<4;i++) {
                float x=9+i*21, h=142-i*32+(side==1 ? 11 : -12);
                bend(x,-12,x+11,h*.56f,x+4,h,2,0xff3f6041);
                for (int j=0;j<9;j++) {
                    float y=-4+j*h/9, xx=x+5*sin(j*.32);
                    leaf(xx,y,(j%2==0?1:-1)*(110+random.nextInt(33)),
                            12+random.nextInt(12),5+random.nextInt(4),3,false);
                }
                if (i%2==1) {
                    for (int j=0;j<10;j++) {
                        float v=h+j*3-33;
                        oval(x+2+(j%2==0?-1:1)*(6-j*.45f),v,5-j*.27f,4,
                                j%3==0 ? 0xffaa8aad : 0xffddbac8);
                    }
                }
            }
            c.restore();
        }
        for (int j=0; j<49; j++) {
            float x=random.nextInt(360), y=random.nextInt(196);
            disc(x,y,.6f+random.nextFloat()*1.8f,0x99fff7cc);
        }
        // Golden oak, a narrow strip of crochet lace and a stitched hem.
        wash(0,200,0,320,0xff91603c,0xffffd48b,0xffe3a361,0xff9a5c35);
        c.drawRect(0,201,360,320,p);
        line(0,206,360,206,2,0xffffdfa1);
        for (int i=0;i<27;i++) {
            int x=random.nextInt(370)-60, y=211+random.nextInt(109);
            bend(x,y,x+42,y-4,x+97,y,.9f,i%2==0?0x50ffe7ad:0x44845329);
        }
        box(0,228,360,289,0,0xfff1debb);
        for (int j=0;j<24;j++) {
            int x=16*j;
            disc(x,288,8,0xffffefd3);
            disc(x,292,2,0xffce945c);
            for (int k=0;k<5;k++) disc(x+2+k*3,283,.65f,0xff9c8869);
        }
        line(0,287,360,287,1.2f,0xffd4bd9b);
        line(0,304,360,304,4,0xff845533);
        line(0,302,360,302,2,0xfff4bd7d);
        for (int j=0;j<3;j++) {
            int x=68+112*j;
            oval(x-6,248,53,11,0x4d553d26);
            oval(x,250,41,7,0x795b442c);
        }
    }

    // Each blade has a curved central rib and two independently lit faces.
    private void leaf(float x,float y,float tilt,float length,float width,int species,boolean detail) {
        int[] tones=GREENS[species];
        c.save(); c.translate(x,y); c.rotate(tilt);
        float h=length,w=width;
        start(0,0);
        path.cubicTo(-w*.8f,-h*.19f,-w*1.52f,-h*.54f,2,-h);
        path.cubicTo(w*.67f,-h*.75f,w*1.87f,-h*.36f,0,0);
        wash(-w,1,w,-h,tones[0],tones[1],tones[2]);
        c.drawPath(path,p);
        start(0,0);
        path.cubicTo(-w*.8f,-h*.19f,-w*1.52f,-h*.54f,2,-h);
        path.quadTo(-3,-h*.53f,0,0);
        solid(0x348bca6f);
        bend(0,0,-3,-h*.53f,2,-h*.96f,detail?1:.6f,0x93d9e584);
        if (detail) {
            for (int j=0;j<3;j++) {
                float v=-h*(.21f+.16f*j);
                line(-1,v,-w*.76f,v-h*.19f,.6f,0x79d6d880);
                line(-1,v,w*.73f,v-h*.23f,.65f,0x67d6d880);
            }
            bend(0,-h*.88f,-w*.72f,-h*.67f,-w*.78f,-h*.5f,.8f,tones[3]);
        }
        c.restore();
    }

    private void stem(float x,float y,float endX,float endY,float bend,float width) {
        float mid=(y+endY)*.5f;
        bend(x,y,bend,mid,endX,endY,width,0xff264e37);
        bend(x+.5f,y,bend+.6f,mid,endX+.5f,endY,width*.42f,0xff87a253);
    }

    private static final int[] STEM_X = {-3, 1, 3};
    private static final int[] BLOOM_Y = {110, 100, 108};
    private static final int[] TILT = {-9, 3, 8};

    // Keep the three familiar faces visible even before the first watering.
    // The mask already contains the new mark when the care animation starts.
    private void bloom(CompanionArt daisy,int j,int mask,float phase) {
        float count = Integer.bitCount(mask);
        float growth = Math.max(0, count - (1-phase));
        float sway = sin(phase*Math.PI) * (j==2 ? -1 : 1);
        float x = STEM_X[j] + 2*sway;
        float y = BLOOM_Y[j] - 4*growth - 2*sway*sway;
        float diameter = 70 + 7*growth;
        glow(x+2, y+5, diameter*.57f, 0x90503d21);
        daisy.gardenBloom(c,x,y,diameter,j,TILT[j]+6*sway);
    }

    private void plant(int j,int mask) {
        pot(j,mask);
        // Keep the foliage low to give each pot a single, clearly readable face.
        for (int side : new int[]{-1,1}) {
            stem(0,191,side*27,140,side*35,2.4f);
            for (int k=0;k<4;k++) {
                float u=side*(11+4*k), v=181-12*k;
                leaf(u,v,side*(58-k*6),34-k*2,j==2?7:9,j,true);
                leaf(u,v,-side*(26+k*7),27,j==2?6:8,j,true);
            }
            leaf(side*27,141,side*36,29,8,j,true);
            leaf(side*29,157,side*64,25,8,j,true);
        }
        stem(0,192,STEM_X[j],BLOOM_Y[j],j==1?-8:7,3.8f);
        for (int k=0;k<5;k++) {
            int side=k%2==0?1:-1;
            float y=190-13*k;
            float u=side*(4+k%3);
            leaf(u,y,side*(63-k*4),k==0?39:34,j==2?8:11,j,true);
        }
        for (int k=0;k<4;k++) {
            int side=k%2==0?1:-1;
            leaf(side*(10+k*4),186,side*(95+15*k),k%2==0?23:19,7,j,true);
        }
        if ((mask&4)!=0) {
            glint(-23,162,4.6f);
            glint(31,174,3.8f);
        }
    }

    private void smallFlower(float x,float y,float r,int color) {
        c.save(); c.translate(x,y);
        for (int k=0;k<5;k++) {
            oval(0,-r*.6f,r*.51f,r*.75f,color);
            c.rotate(72);
        }
        disc(0,0,r*.44f,0xffe6a438);
        c.restore();
    }

    private void enamel(int j,float r) {
        wash(-r,0,r,3,GLAZE[j]);
    }

    private void pot(int j,int mask) {
        int ink=j==0 ? 0xff355c7c : j==1 ? 0xffffdb97 : 0xffffe0ac;
        float r=j==1?36:43;
        // A low saucer beneath a flared cachepot, a round bowl, or a terracotta taper.
        enamel(j,40);
        c.drawRoundRect(-39,240,39,251,6,6,p);
        oval(0,242,39,5,0xff78452c);
        oval(0,243,38,4,0x72ffdda1);
        bend(-35,246,0,254,36,246,1,ink);
        start(-r+3,189);
        if (j==0) {
            path.cubicTo(-41,206,-36,226,-27,243);
            path.quadTo(0,251,27,243);
            path.cubicTo(36,226,41,206,r-3,189);
        } else if (j==1) {
            path.cubicTo(-53,209,-44,235,-24,243);
            path.quadTo(0,250,24,243);
            path.cubicTo(44,235,53,209,r-3,189);
        } else {
            path.lineTo(-29,244); path.quadTo(0,249,29,244); path.lineTo(40,189);
        }
        path.close();
        enamel(j,43); c.drawPath(path,p);
        stroke(1.05f,0x604f3926);
        c.save(); c.clipPath(path);
        wash(0,193,0,247,0x93473723,0x11473723,0x00ffffff,0x5745342c);
        c.drawRect(-48,191,48,249,p);
        if (j==2) {
            for (int k=-5;k<=5;k++) {
                line(k*8,197,k*5,247,1.3f,0x5ca4492e);
                line(k*8+2,198,k*5+2,247,1.1f,0x40ffdeb5);
            }
            bend(-42,207,0,216,42,207,3,ink);
            bend(-42,229,0,240,42,229,2,ink);
            for (int k=-3;k<=3;k++) {
                int x=k*13, y=223-k*k/2;
                start(x-6,y);path.lineTo(x,y-7);path.lineTo(x+6,y);path.lineTo(x,y+7);
                path.close();stroke(1.3f,ink);
                disc(x,y,1.95f,ink);
            }
        } else {
            bend(-41,202,0,214,41,202,j==0?2.1f:1.1f,ink);
            bend(-35,233,0,242,35,233,1.8f,ink);
            for (int side : new int[]{-1,1}) {
                c.save(); c.scale(side,1);
                start(0,229);path.cubicTo(17,233,18,211,38,217); stroke(1.1f,ink);
                for (int k=0;k<4;k++) {
                    int x=9+k*6, y=228-k*4;
                    c.save();c.translate(x,y);
                    c.rotate(k%2==0?-24:52);
                    oval(0,k%2==0?-4:4,1.85f,4.4f,ink);
                    c.restore();
                }
                smallFlower(27,225,j==0?3.5f:2.6f,ink);
                c.restore();
            }
            smallFlower(0,219,j==0?6.6f:5.6f,ink);
            disc(0,219,2.4f,j==0?0xffe6af56:0xff9d5a31);
            for (int k=-3;k<=3;k++) disc(k*8,241-k*k*.45f,.85f,ink);
        }
        bend(21,203,32,211,23,227,4,0x25fff9df);
        c.restore();
        enamel(j,r);
        c.drawRoundRect(-r,184,r,198,5,5,p);
        bend(-r+2,195,0,202,r-2,195,1.1f,ink);
        oval(0,185,r,8,ink);
        oval(0,185,r-2,6.6f,0xff6a3826);
        oval(0,186,r-4,5.6f,(mask&1)!=0 ? 0xff362622 : 0xff805136);
        for (int k=0;k<19;k++) {
            disc(-31+k*3.4f,186+sin(k*4)*2,1.05f,(mask&2)!=0&&k%3==0?0xffdba966:0xff996545);
        }
    }

    private void badge(int mask,boolean chosen,float t) {
        int shade=chosen ? DARK : 0xfffff6dc;
        int mark=chosen ? IVORY : DARK;
        c.save();
        c.translate(0,270);
        if (chosen) {
            float s=1+.09f*sin(t*Math.PI);
            c.scale(s,s);
            start(-7,-10);path.lineTo(0,-17);path.lineTo(7,-10);path.close();
            solid(DARK);
        }
        box(-37,-10,37,14,12,0x48744c30);
        box(-37,-12,37,12,12,shade);
        for (int k=0;k<3;k++) {
            int x=21*(k-1);
            if ((mask&(1<<k))!=0) {
                disc(x,0,7.3f,mark);
                line(x-3.3f,0,x-.6f,2.6f,1.8f,shade);
                line(x-.6f,2.6f,x+3.7f,-3,1.8f,shade);
            } else {
                outline(1.55f,mark);
                c.drawCircle(x,0,5.6f,p);
            }
        }
        c.restore();
    }

    private void care(int action,float t) {
        if (action==2) {
            c.save();
            float x=26*sin(t*12);
            float y=147+34*t;
            c.translate(x,y); c.rotate(18*sin(t*10));
            box(-18,-11,18,12,5,0xffbd8054);
            box(-18,-13,18,8,5,0xffffd991);
            line(-12,-7,11,-7,2,0xffde9d6c);
            line(-12,-3,11,-3,1.3f,0xffde9d6c);
            glint(-22,4,8); glint(20,-12,5);
            c.restore();
        } else {
            for (int k=0;k<12;k++) {
                float u=(t-k*.036f)*1.69f;
                if (u<=0 || u>=1) continue;
                // Direct the drops to the soil below the face.
                float x=(k*17%58-29)*(1.2f-.2f*u), y=135+u*51;
                if (action==0) {
                    start(x,y-8);path.cubicTo(x-13,y+9,x+13,y+9,x,y-8);
                    solid(0xff6fcbd9);stroke(1,0xfffff8dd);
                    disc(x+1.5f,y,1.2f,WHITE);
                } else {
                    disc(x,y,4.6f,IVORY);
                    disc(x,y,3.8f,0xff93542c);
                    disc(x+1,y-1,1.5f,0xffefb66d);
                }
            }
        }
    }
}
