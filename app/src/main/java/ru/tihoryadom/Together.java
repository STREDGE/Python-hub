package ru.tihoryadom;

import android.animation.ValueAnimator;
import android.graphics.*;
import android.view.View;

/** Small, locally rendered scenes, driven by the practice clock when a timer is present. */
final class Together extends View {
    private static final int CREAM=0xfffff4d8, INK=0xff634431, SAGE=0xff738957;
    private static final float[] MOUTH_X={11,-4,8,-44}, MOUTH_Y={112,133,91,101};
    private final MainActivity a;
    private String scene;
    void act(String pose){scene=pose;invalidate();}
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path=new Path();
    private Canvas c;
    private float t;
    private int kind;
    private int guest=-1;
    void guest(int index){guest=index;invalidate();}

    Together(MainActivity a,String scene){
        super(a);this.a=a;this.scene=scene;
        p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }
    private float sin(float v){return (float)Math.sin(v);}
    private float cos(float v){return (float)Math.cos(v);}
    private void color(int ink){p.setColor(ink);p.setStyle(Paint.Style.FILL);}
    private void line(int ink,float stroke){p.setColor(ink);p.setStrokeWidth(stroke);p.setStyle(Paint.Style.STROKE);}
    private void oval(float x,float y,float w,float h,int ink){
        color(ink);c.drawOval(x-w,y-h,x+w,y+h,p);
    }
    private void rect(float l,float top,float r,float b,float radius,int ink){
        color(ink);c.drawRoundRect(l,top,r,b,radius,radius,p);
    }
    private void arc(float x,float y,float mx,float my,float endX,float endY,int ink,float w){
        path.rewind();path.moveTo(x,y);path.quadTo(mx,my,endX,endY);line(ink,w);c.drawPath(path,p);
    }
    private void hand(float x,float y,float angle){
        c.save();c.rotate(angle,x,y);
        int coat=kind==1?0xffeb9b43:kind==3?0xffb5945d:0xff879047;
        oval(x,y+1,9,7,0x45764426);
        oval(x,y,9,7,coat);
        oval(x+3,y-5,4,3,coat);
        arc(x-6,y-2,x-4,y-5,x+1,y-4,0x85fff0af,1.4f);
        c.restore();
    }

    private void cup(float x,float y){
        float sip=(float)Math.pow(.5-.5*cos(t),1.85);
        float restX=kind==3?x-40:x-21;
        c.save();
        c.translate(restX*(1-sip)+x*sip,169*(1-sip)+(y+3)*sip);
        c.rotate(-14*sip);
        for(int i=0;i<2;i++){
            float z=-7+12*i, wave=sin(t*2+i);
            arc(z,-5,z-7*wave,-12,z+3*wave,-21,0xc0fffdf1,2.1f);
        }
        line(0xff517069,6);
        c.drawOval(11,3,32,21,p);
        path.rewind();path.moveTo(-21,0);
        path.quadTo(-21,24,-10,27);path.lineTo(10,27);path.quadTo(21,24,21,0);
        path.close();color(0xff91b7a3);c.drawPath(path,p);line(0xff526d5d,1.8f);c.drawPath(path,p);
        oval(0,0,21,5,CREAM);oval(0,1,18,3.2f,0xff94552b);
        arc(-15,6,-14,17,-11,19,0xa0f9f1d7,2);
        heart(1,14,5,CREAM);
        hand(-21,14,-28);hand(22,14,25);
        c.restore();
    }

    private void heart(float x,float y,float size,int ink){
        c.save();c.translate(x,y);c.scale(size/10,size/10);
        path.rewind();path.moveTo(0,10);
        path.cubicTo(-22,-7,-5,-15,0,-5);
        path.cubicTo(5,-15,22,-7,0,10);color(ink);c.drawPath(path,p);
        c.restore();
    }

    private void blanket(float x){
        float snug=.5f-.5f*cos(t);
        float top=kind==3?122:kind==1?144:131;
        c.save();c.translate(x,top-5*snug);
        float h=197-top+5*snug;
        path.rewind();path.moveTo(-63,-4);path.quadTo(-35,14,0,12);
        path.quadTo(44,12,65,-5);path.cubicTo(82,6,79,h-11,61,h);
        path.quadTo(0,h+9,-58,h);path.cubicTo(-82,h-2,-83,9,-63,-4);
        path.close();
        color(0xff99a691);c.drawPath(path,p);
        c.save();c.clipPath(path);
        for(int i=-4;i<5;i++){
            rect(18*i-3,-5,18*i+3,h+8,1,0x65fff8d8);
            rect(-81,18*i,81,18*i+6,1,0x52fff6d8);
            line(0x5c576e56,1);c.drawLine(-80,18*i+9,80,18*i+9,p);
        }
        arc(-71,1,-1,50,59,12,0xff778370,9);
        arc(-71,-2,-1,45,59,9,0xfff3ddbc,8);
        arc(69,0,44,21,-61,h,0xff63765a,11);
        arc(68,-2,44,19,-61,h-2,0xffffedc5,8);
        c.restore();
        line(0xff78896f,1.4f);c.drawPath(path,p);
        hand(-41+17*snug,20+6*snug,22);hand(41-17*snug,23+5*snug,-24);
        c.restore();
        heart(x+84,80+6*cos(t),7,0xffc58376);heart(x+96,61+7*cos(t),4,0xffcf9a80);
    }

    private void flower(float x,float y){
        arc(x,y,x-9,165,x-31,198,SAGE,3);
        oval(x-2,y+26,12,5,SAGE);oval(x-19,y+36,11,4,0xff91a666);
        for(int i=0;i<8;i++){
            c.save();c.rotate(i*45+t*1.6f,x,y);oval(x,y-11,5,10,0xfffff8e9);c.restore();
        }
        oval(x,y,8,8,0xffcc9840);
        float breath=(1-cos(t))*.5f;
        for(int i=0;i<3;i++){
            float at=(breath+i*.24f)%1;
            oval(x+25+at*30,y-11*sin(at*3.14f)-i*4,2,2,0xc2fffef3);
        }
    }

    private void listening(float x){
        for(int i=0;i<3;i++){
            float phase=(t/(2*(float)Math.PI)+i/3f)%1;
            c.save();c.translate(x+(i==1?93:-88)+10*sin(phase*6),143-90*phase);
            c.rotate(10*sin(phase*6));
            int tone=i==1?0xff937146:0xff677c54;
            oval(0,0,6,4,tone);rect(3,-18,6,1,1,tone);
            arc(5,-17,13,-15,12,-10,tone,3);
            c.restore();
        }
    }

    private void window(){
        rect(24,12,174,184,15,0xffb1916e);
        rect(29,17,169,179,11,0xffb7d9de);
        oval(65,53,22,22,0xffffdc89);
        for(int i=0;i<3;i++)oval(100+17*i+7*sin(t),53-i%2*4,14,7,0xfffdf5e5);
        rect(30,127,169,179,10,0xffa7bc84);
        rect(30,88,169,94,0,CREAM);rect(94,16,101,179,0,CREAM);
        rect(16,177,183,187,4,0xffa77953);
    }
    private void trail(){
        oval(160,188,153,16,0x91bdc995);
        for(int i=0;i<5;i++){
            float x=8+(310+i*62-(t%(2*(float)Math.PI))*62/6.283186f)%310;
            arc(x,189,x-3,173,x-6,168,SAGE,2);
            oval(x-6,166,4,5,0xffce865f);
            oval(x+1,180,4,2,SAGE);
        }
    }
    private void write(float x){
        rect(x-72,159,x+74,199,8,0xffc79a65);
        rect(x-54,156,x+46,193,5,0xfffff8e7);
        float tip=x-43+74*(.5f-.5f*cos(t));
        for(float xx=x-43;xx<tip;xx+=1.2f)
            oval(xx,177+4*sin(xx*.33f),1.25f,1.25f,0xff6a926b);
        float y=177+4*sin(tip*.33f);
        line(INK,4);c.drawLine(tip,y,tip+6,y-8,p);
        line(0xffd69a46,7);c.drawLine(tip+4,y-5,tip+35,y-43,p);
        hand(tip+16,y-18,-43);
    }
    private void phone(float x){
        c.save();c.translate(x-41,152+sin(t)*4);c.rotate(-12);
        rect(-15,-24,15,24,6,0xff4b6357);rect(-12,-19,12,17,2,0xffdceace);
        heart(0,0,7,0xffc77767);
        hand(-12,10,10);
        c.restore();
        float y=62+sin(t)*5;
        rect(x-104,y,x-61,y+26,12,CREAM);
        for(int i=0;i<3;i++)oval(x-92+i*10,y+13+sin(t*2+i)*2,2.5f,2.5f,SAGE);
    }

    private void drop(float x,float y,float size){
        c.save();c.translate(x,y);c.scale(size,size);
        path.rewind();path.moveTo(0,-6);
        path.cubicTo(-1,-3,-5,1,-3,4);
        path.cubicTo(0,8,7,5,0,-6);
        color(0xff579fbe);c.drawPath(path,p);
        arc(-1,0,-2,3,0,3,0xffcbf0f3,1.3f);
        c.restore();
    }

    private void palm(float wristX,float wristY,float x,float y,float angle){
        int skin=kind==1?0xffefa043:kind==3?0xffc6a066:0xff98a64e;
        int coat=kind==1?0xffbc7335:kind==3?0xffa87948:0xff718043;
        arc(wristX,wristY,wristX-11,wristY+11,x+7,y,INK,14);
        arc(wristX,wristY,wristX-11,wristY+11,x+7,y,coat,10);
        c.save();c.translate(x,y);c.rotate(angle);
        path.rewind();path.moveTo(9,-3);
        path.quadTo(3,-11,-4,-10);path.quadTo(-10,-9,-5,-5);
        path.lineTo(-2,-3);path.quadTo(-11,-3,-17,-8);
        path.cubicTo(-24,-11,-20,1,-9,5);path.quadTo(0,9,10,5);
        path.close();color(skin);c.drawPath(path,p);line(INK,1.6f);c.drawPath(path,p);
        arc(-17,-3,-13,1,-8,1,0xb4896536,1.6f);
        arc(1,-4,4,-3,5,0,0x88fff1bb,1.6f);
        c.restore();
    }

    private void water(float x){
        // Ceramic basin with a recessed water surface and a fixed chrome tap.
        path.rewind();path.moveTo(44,168);path.lineTo(211,168);
        path.quadTo(203,197,174,199);path.lineTo(77,199);
        path.quadTo(49,196,44,168);path.close();
        color(0xffb7d1cb);c.drawPath(path,p);line(0xff587879,2);c.drawPath(path,p);
        oval(127,168,84,12,0xff587879);
        oval(127,167,82,10,0xfffff8dd);
        oval(127,168,69,7,0xff86c8dd);
        arc(58,183,78,194,115,192,0xffe6ead1,3);
        rect(48,154,80,164,5,0xff627777);
        rect(50,154,78,160,3,0xffc8dedb);
        path.rewind();path.moveTo(64,154);path.lineTo(64,87);
        path.cubicTo(64,48,121,48,121,78);
        line(0xff42595d,19);c.drawPath(path,p);
        line(0xff94aeb2,15);c.drawPath(path,p);
        line(0xffe3eeee,5);c.drawPath(path,p);
        rect(48,98,79,115,5,0xff50676e);
        rect(50,99,77,111,4,0xffa0bdc4);
        oval(64,105,6,6,0xff317ea4);
        rect(110,74,132,88,4,0xff47616a);
        rect(111,76,131,84,3,0xffbad3d6);
        // The stream always meets the cupped hands, including at rest.
        float y=139+3*sin(t*2), drift=3*sin(t);
        float flow=t/6.2831853f;
        rect(114,88,128,y,4,0xff4a9ebf);
        rect(116,88,126,y,3,0xff80d2ed);
        for(int i=0;i<4;i++){
            float v=(flow*9+i*.25f)%1, top=89+v*(y-9-89);
            rect(117+i%2*5,top,119.5f+i%2*5,top+7,1,0xffdbfbff);
        }
        palm(x-15,kind==1?158:146,132+drift,y,-6);
        palm(x-43,165,121-drift,y+11,8);
        arc(110,y-1,121,y+7,134,y-1,0xff5fb9dc,5);
        arc(111,y-2,120,y+4,130,y-2,0xffddfaff,2);
        for(int side=-1;side<=1;side+=2){
            for(int i=0;i<3;i++){
                float f=(flow*5+i/3f+(side+1)*.08f)%1;
                float px=121+side*(8+20*f);
                drop(px,y-2-56*f*(1-f)+27*f*f,.75f-.27f*f);
            }
            float w=(flow*4+.1f*side+1)%1;
            float center=121+side*28;
            arc(center-13*w,167,center,172,center+13*w,167,0xffe4faf4,1.8f);
        }
    }

    private void fabric(float x){
        // A swatch draped over the edge of a wooden table, with a moving hand.
        rect(54,158,266,188,7,0xff936a44);
        rect(52,151,268,169,7,0xffc49865);
        rect(55,152,265,157,2,0xffe5bc88);
        arc(62,176,76,181,96,177,0xff805a3b,1.6f);
        rect(107,145,220,192,5,0xff845e49);
        rect(108,146,219,190,5,0xffc88068);
        for(int i=0;i<10;i++){
            float u=112+i*11;
            rect(u,146,u+5,190,1,0x77ffe4b2);
            line(0xffaa594e,1.2f);c.drawLine(u+7,148,u+7,189,p);
            rect(u+1,190,u+4,197,1.5f,0xfff3d09f);
        }
        for(int i=0;i<4;i++)rect(108,151+i*10,219,154+i*10,1,0x81ffe0b0);
        arc(108,166,164,163,219,166,0xfff8d7a4,2);
        float tip=x+31*sin(t);
        oval(tip,162,15,4,0x50703c2c);
        hand(tip,156,15*cos(t));
        hand(209,152,-12);
    }

    private void standing(){
        float press=.5f-.5f*cos(t);
        float mid=kind==2?167:kind==0?164:160;
        int leg=kind==1?0xffd88c42:kind==3?0xffb8996e:0xff7c914c;
        rect(48,180,272,200,7,0xffa58154);
        rect(48,180,272,195,7,0xffdeb885);
        arc(62,189,81,186,111,190,0xffc5955c,2);
        arc(214,188,234,184,257,188,0xffc5955c,2);
        oval(mid,186,58+14*press,9,0x88fff1b3);
        // Keep both soles fixed. Only the upper body rises slightly with the breath.
        for(int side=-1;side<=1;side+=2){
            float ankle=mid+side*14;
            oval(ankle+side*4,188,17,3,0x665c462e);
            arc(mid+side*9,144,ankle,165,ankle,181,INK,14);
            arc(mid+side*9,144,ankle,165,ankle,181,leg,10);
            float foot=ankle+side*5;
            rect(foot-14,176,foot+14,189,6,INK);
            rect(foot-12,177,foot+12,186,5,leg);
            arc(foot-6,181,foot-4,178,foot+3,179,0x90fff1bc,2);
            float mark=foot+side*(21+5*press);
            arc(mark,179,mark+side*6,181,mark+side*9,186,SAGE,2.4f);
            arc(mark+side*5,174,mark+side*12,177,mark+side*16,185,SAGE,2);
        }
        c.save();c.clipRect(46,4,274,157);
        c.translate(76,2+2*press);a.art.get(kind).draw(c,168,176,t);c.restore();
    }

    private void warm(float x){
        float shift=6*sin(4*t);
        int coat=kind==1?0xffda893d:kind==3?0xffb98a55:0xff7c914c;
        int skin=kind==1?0xfff6b858:kind==3?0xffe6bc81:0xffabb967;
        for(int side=-1;side<=1;side+=2){
            float y=162+side*shift, px=x+side*6;
            arc(x+side*35,145,x+side*38,178,px,y+8,INK,13);
            arc(x+side*35,145,x+side*38,178,px,y+8,coat,9);
            oval(px,y,7.3f,17,INK);
            oval(px,y,5.6f,15,skin);
            oval(px+side*5,y+4,4,7,coat);
            arc(px+side*3,y-9,px+side*4,y-6,px+side*3,y-3,CREAM,1.6f);
            float u=x+side*21;
            arc(u,155+shift*.2f,u+side*5,150,u,145+shift*.2f,0xffcd7941,2.3f);
            arc(u,145+shift*.2f,u-side*4,140,u,136+shift*.2f,0xffdf995a,2.3f);
        }
    }

    private void listen(float x){
        float pulse=.5f-.5f*cos(t);
        float earX=x+(kind==3?-75:-62);
        float earY=MOUTH_Y[kind]-21;
        hand(earX+2*pulse,earY+6,-66);
        for(int i=0;i<3;i++){
            float r=11+i*7+3*pulse;
            arc(earX-r,earY-r*.62f,earX-2*r,earY,earX-r,earY+r*.62f,
                i==0?0xff657846:0xff93a466,2.7f);
            arc(x+78+r*.45f,earY+6-r*.4f,x+78+r,earY+6,
                x+78+r*.45f,earY+6+r*.4f,0xffb38a58,2);
        }
    }

    private void lens(float x){
        float y=119+sin(t)*21;
        x-=64+12*cos(t);
        line(INK,8);c.drawLine(x-13,y+15,x-31,y+38,p);
        oval(x,y,23,23,0x7fbae6e6);
        line(0xff6b804e,5);c.drawCircle(x,y,23,p);
        arc(x-14,y-4,x-11,y-13,x-4,y-15,0xfffff8db,3);
        hand(x-22,y+24,15);
    }
    void frame(Canvas out,String pose,float phase,boolean small){
        if(a.companions.selected()<0)return;
        drawScene(out,guest<0?a.activityCompanion():guest,pose,phase,small);
    }

    void drawScene(Canvas out,int index,String pose,float phase,boolean small){
        c=out;t=phase;kind=index;
        c.save();
        if(small){c.translate(160,105);c.scale(1.09f,1.09f);c.translate(-160,-105);}
        if(!small)oval(160,195,120,8,0x256d573d);
        float x=160;
        float nod=0,bob=0;
        if(pose.equals("support")){
            standing();c.restore();c=null;return;
        }
        if(pose.equals("window")){window();x=210;nod=-5+3*cos(t);}
        if(pose.equals("walk")){trail();bob=-7*Math.abs(sin(t*2));nod=3*cos(t*2);}
        if(pose.equals("music")){listening(x);nod=4*sin(2*t);}
        if(pose.equals("rest")){oval(x,182,89,20,0xffc49a86);nod=3*sin(t);bob=5*sin(t);}
        if(pose.equals("look"))nod=5*sin(t);
        if(pose.equals("water")){x=202;nod=-6+2*sin(t);bob=2*cos(t);}
        if(pose.equals("listen")){x=168;nod=-7+3*cos(t);bob=-2*sin(t);}
        if(pose.equals("fabric"))nod=3*cos(t);
        if(pose.equals("smell")){x=195;nod=-5+9*cos(t);bob=-3*sin(t);}
        if(pose.equals("tea")){x=177;nod=-3+3*cos(t);}
        if(pose.equals("hug"))nod=3*sin(t);
        c.save();c.translate(x,196+bob);c.rotate(nod);
        c.translate(-84,-176);a.art.get(index).draw(c,168,176,t);c.restore();
        switch(pose){
            case "tea" -> cup(x+MOUTH_X[kind],MOUTH_Y[kind]);
            case "hug" -> blanket(x);
            case "fabric" -> fabric(x);
            case "warm" -> warm(x);
            case "listen" -> listen(x);
            case "smell" -> flower(x+MOUTH_X[kind]-53+10*cos(t),MOUTH_Y[kind]+6+4*sin(t));
            case "water" -> water(x);
            case "write" -> write(x);
            case "talk" -> phone(x);
            case "look" -> lens(x);
            case "care" -> {heart(x+78,73+6*cos(t),11,0xffc77d6a);heart(x+98,53+7*sin(t),6,0xffcf9276);}
        }
        c.restore();c=null;
    }

    @Override protected void onDraw(Canvas canvas){
        if(a.companions.current()==null)return;
        boolean moving=hasWindowFocus() && a.companions.moving() && ValueAnimator.areAnimatorsEnabled();
        float t=moving? (float)(2*Math.PI*(android.os.SystemClock.uptimeMillis()%6000)/6000.0):0;
        float scale=Math.min(getWidth()/250f,getHeight()/218f);
        canvas.save();canvas.translate(getWidth()/2f-160*scale,getHeight()/2f-105*scale);
        canvas.scale(scale,scale);frame(canvas,scene,t,true);canvas.restore();
        if(moving)postInvalidateDelayed(66);
    }

    @Override public void onWindowFocusChanged(boolean focused){super.onWindowFocusChanged(focused);invalidate();}
}
