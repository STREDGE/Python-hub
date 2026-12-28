package ru.tihoryadom;

import android.animation.ValueAnimator;
import android.graphics.*;
import android.view.View;

/** Small, locally rendered scenes, driven by the practice clock when a timer is present. */
final class Together extends View {
    private static final float[] MOUTH_X={11,-4,8,-44}, MOUTH_Y={112,133,91,101};
    private final MainActivity a;
    private String scene;
    void act(String pose){scene=pose;invalidate();}
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path=new Path();
    private Canvas c;
    private float t;
    private int kind;
    private final TeaCup teaCup=new TeaCup();
    private final FeltComfort comfort=new FeltComfort();
    private final FeltWater waterArt=new FeltWater();
    private final FeltTools tools=new FeltTools();
    private int guest=-1, emotion=-1;
    void feeling(int choice){emotion=choice<0?6:choice;invalidate();}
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
    private void heart(float x,float y,float size,int ink){
        c.save();c.translate(x,y);c.scale(size/10,size/10);
        path.rewind();path.moveTo(0,10);
        path.cubicTo(-22,-7,-5,-15,0,-5);
        path.cubicTo(5,-15,22,-7,0,10);color(ink);c.drawPath(path,p);
        c.restore();
    }

    // Two distant sources take turns. The arcs stay clear of both the face and its silhouette.
    private void listen(float x){
        for(int side=-1;side<=1;side+=2){
            float turn=side*sin(t);
            float focus=.5f+.5f*turn;
            c.save();c.translate(x+side*7*focus,114);c.scale(side,1);
            for(int i=0;i<3;i++){
                float r=70+9*i-3*focus;
                float size=10+i*4;
                int alpha=(int)((.16f+.84f*focus)*(175+68*sin(2*t+i*.83f)));
                path.rewind();path.moveTo(r+6,-size);path.quadTo(r-6,0,r+6,size);
                line(Color.argb(alpha/4,135,125,69),7);c.drawPath(path,p);
                line(Color.argb(alpha,99,113,63),3.7f);c.drawPath(path,p);
                line(Color.argb(alpha/2,255,243,162),1);c.drawPath(path,p);
            }
            c.restore();
        }
    }

    private void smell(float x){
        float lift=(1-cos(t))*.5f;
        float gripX=x-34-4*lift,gripY=158-4*lift;
        float blossomX=x-75+35*lift,blossomY=129-28*lift;
        float tipX=gripX+10+7*lift;
        path.rewind();path.moveTo(tipX,179);
        path.quadTo(gripX+4,169,gripX,gripY);
        path.quadTo(gripX-4-7*lift,gripY-20,blossomX,blossomY);
        line(0xff56542a,5);c.drawPath(path,p);
        line(0xff879048,3.8f);c.drawPath(path,p);
        line(0xffb7b76a,1.3f);c.drawPath(path,p);
        CompanionArt daisy=a.art.get(2);
        daisy.sprig(c,gripX-1,gripY-5,-122+6*lift,.14f);
        daisy.sprig(c,gripX-5,gripY+5,3-6*lift,.135f);
        daisy.flower(c,blossomX,blossomY,-24+31*lift);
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
            waterArt.standing(c,a,kind,t,emotion);c.restore();c=null;return;
        }
        if(pose.equals("window")){tools.window(c);x=210;nod=-5+3*cos(t);}
        if(pose.equals("walk")){tools.trail(c,t);bob=-7*Math.abs(sin(t*2));nod=3*cos(t*2);}
        if(pose.equals("music")){tools.music(c,x,t);nod=4*sin(2*t);}
        if(pose.equals("rest")){oval(x,182,89,20,0xffc49a86);nod=3*sin(t);bob=5*sin(t);}
        if(pose.equals("look"))nod=5*sin(t);
        if(pose.equals("water")){x=202;nod=-6+2*sin(t);bob=2*cos(t);}
        if(pose.equals("listen")){nod=5*sin(t);bob=-1.2f*sin(2*t);}
        if(pose.equals("fabric"))nod=3*cos(t);
        if(pose.equals("smell")){x=186;nod=-4+3*cos(t);}
        if(pose.equals("tea")){x=177;nod=-3+3*cos(t);}
        if(pose.equals("hug"))nod=3*sin(t);
        c.save();c.translate(x,196+bob);c.rotate(nod);
        boolean activeHands=switch(pose){
            case "water","warm","fabric","tea","hug","write","talk"->true;
            default->false;
        };
        c.translate(-84,-176);a.art.get(index).draw(c,168,176,t,emotion,activeHands);c.restore();
        switch(pose){
            case "tea" -> teaCup.draw(c,kind,x+MOUTH_X[kind],MOUTH_Y[kind],t);
            case "hug" -> comfort.blanket(c,kind,x,t);
            case "fabric" -> comfort.fabric(c,kind,x,t);
            case "warm" -> waterArt.warm(c,kind,x,t);
            case "listen" -> listen(x);
            case "smell" -> smell(x);
            case "water" -> waterArt.water(c,kind,x,t);
            case "write" -> tools.write(c,kind,x,t);
            case "talk" -> tools.phone(c,kind,x,t);
            case "look" -> tools.lens(c,kind,x,t);
            case "care" -> {if(emotion>=0 && emotion!=4)break;heart(x+78,73+6*cos(t),11,0xffc77d6a);heart(x+98,53+7*sin(t),6,0xffcf9276);}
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
