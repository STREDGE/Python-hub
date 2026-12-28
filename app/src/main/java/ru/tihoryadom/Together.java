package ru.tihoryadom;

import android.animation.ValueAnimator;
import android.graphics.*;
import android.view.View;

/** Small, locally rendered scenes, driven by the practice clock when a timer is present. */
final class Together extends View {
    private static final int CREAM=0xfffff4d8, INK=0xff634431, SAGE=0xff738957;
    private static final float[] MOUTH_X={11,-4,8,-44}, MOUTH_Y={112,133,91,101};
    private final MainActivity a;
    private final String scene;
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path=new Path();
    private Canvas c;
    private float t;
    private int kind;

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

    private void water(float x){
        oval(x-15,184,72,17,0xff84b4c3);
        for(int i=0;i<3;i++){
            float v=(t/(2*(float)Math.PI)*2+i*.33f)%1;
            oval(x-87+i*21,107+63*v,4,6,0xff659fae);
            arc(x-86+i*21,181,x-66+i*21,189,x-54+i*21,178,0xffc9e8e6,2);
        }
        hand(x-45,169+8*sin(t*2),28);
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
        drawScene(out,a.companions.selected(),pose,phase,small);
    }

    void drawScene(Canvas out,int index,String pose,float phase,boolean small){
        c=out;t=phase;kind=index;
        c.save();
        if(small){c.translate(160,105);c.scale(1.09f,1.09f);c.translate(-160,-105);}
        if(!small)oval(160,195,120,8,0x256d573d);
        float x=160;
        float nod=0,bob=0;
        if(pose.equals("support")){
            float settle=.5f-.5f*cos(t);
            rect(40,185,280,199,7,0xffac9068);
            rect(199,55,249,193,20,0xff8d9f7f);
            rect(204,55,226,184,11,0xffa4b898);
            oval(160,189,72,8,0xff687c56);
            oval(160,189,51+16*settle,6,0xffe6d3ac);
            bob=-12*(1-settle);
            nod=3*settle;
            x=152+7*settle;
        }
        if(pose.equals("window")){window();x=210;nod=-5+3*cos(t);}
        if(pose.equals("walk")){trail();bob=-7*Math.abs(sin(t*2));nod=3*cos(t*2);}
        if(pose.equals("music")){listening(x);nod=4*sin(2*t);}
        if(pose.equals("rest")){oval(x,182,89,20,0xffc49a86);nod=3*sin(t);bob=5*sin(t);}
        if(pose.equals("look"))nod=5*sin(t);
        if(pose.equals("smell")){x=195;nod=-5+9*cos(t);bob=-3*sin(t);}
        if(pose.equals("tea")){x=177;nod=-3+3*cos(t);}
        if(pose.equals("hug"))nod=3*sin(t);
        c.save();c.translate(x,196+bob);c.rotate(nod);
        c.translate(-84,-176);a.art.get(index).draw(c,168,176,t);c.restore();
        switch(pose){
            case "tea" -> cup(x+MOUTH_X[kind],MOUTH_Y[kind]);
            case "hug","fabric" -> blanket(x);
            case "smell" -> flower(kind==3?88:120,MOUTH_Y[kind]+6+4*sin(t));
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
