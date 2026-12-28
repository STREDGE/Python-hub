package ru.tihoryadom;

import android.animation.ValueAnimator;
import android.graphics.*;
import android.view.View;
import java.io.IOException;
import java.io.InputStream;

/** Articulated parts traced in the coordinate system of the original felt photographs. */
final class CompanionArt {
    static final String[] NAMES={"Мята","Огонёк","Ромашка","Улитка"};
    private final Paint wool=new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint trim=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path[] parts;
    private final int kind;
    private final Bitmap sheet;
    private final boolean available;
    private static final float[] HEIGHT={910,910,890,805}, CENTER={362,1094,355,1125};
    private static final float[] FLOOR={906,910,900,888};

    private static Path contour(int x,int y,int... coords) {
        Path p=new Path();p.moveTo(x,y);
        for(int i=0;i<coords.length;i+=6)
            p.cubicTo(coords[i],coords[i+1],coords[i+2],coords[i+3],coords[i+4],coords[i+5]);
        p.close();return p;
    }

    private static Path[] mint(){
        return new Path[]{
            contour(310,770, 318,800,312,827,315,845, 270,851,254,914,313,905,
                410,911,365,863,367,820, 388,840,392,831,410,820,
                407,845,389,882,405,894, 426,905,506,912,502,883,
                506,866,482,846,458,840, 458,820,458,800,460,775),
            contour(555,592, 590,545,636,659,613,714, 595,775,540,756,565,708, 585,663,571,646,555,592),
            contour(386,837, 332,795,275,765,231,706, 183,699,176,684,166,648,
                137,630,106,586,137,581, 123,579,84,510,124,517,
                109,498,79,423,125,440, 104,416,107,349,137,372,
                133,338,145,284,174,308, 180,263,192,226,217,248,
                231,200,246,177,267,200, 275,168,297,141,319,165,
                343,129,367,115,375,135, 394,109,410,99,417,115,
                452,56,536,42,552,84, 498,74,490,108,496,183,
                511,176,519,203,516,234, 530,222,542,248,543,277,
                557,266,570,291,571,323, 590,310,594,346,595,377,
                620,359,620,410,609,443, 646,425,617,499,611,511,
                637,502,618,549,595,572, 602,582,581,651,541,690,
                560,711,515,733,501,742, 519,756,460,783,386,837)
        };
    }

    private static Path[] flame(){
        return new Path[]{
            contour(961,454, 972,268,1299,242,1210,104, 1270,123,1319,199,1253,304,
                1223,365,1240,394,1255,443, 1189,470,1048,462,961,454),
            contour(931,454, 952,396,949,367,919,334, 940,434,823,414,811,585,
                802,658,839,732,881,773, 852,813,899,916,982,906,
                1020,904,988,888,1037,892, 1073,897,1091,893,1107,886,
                1130,933,1230,908,1255,839, 1337,763,1409,639,1354,522,
                1321,456,1268,414,1303,327, 1268,353,1257,369,1246,414,
                1221,366,1252,345,1215,305, 1141,325,1038,318,981,373,
                956,416,955,439,931,454)
        };
    }

    private static Path[] daisy(){
        return new Path[]{
            contour(484,620, 553,600,542,481,664,469, 640,556,642,569,505,627,
                526,663,575,809,479,804, 467,834,454,847,451,853,
                516,897,459,910,407,892, 392,870,420,839,414,816,
                402,822,396,824,381,821, 368,876,391,907,316,899,
                284,891,335,853,335,850, 341,840,340,821,341,811,
                288,815,262,749,309,671, 271,725,225,746,184,758,
                215,659,262,639,303,627, 338,519,414,505,484,620),
            contour(338,130, 345,27,452,104,426,174, 495,100,622,225,559,227,
                571,236,555,240,557,257, 638,218,696,359,569,345,
                666,348,688,455,566,434, 624,504,568,546,501,494,
                572,603,458,640,414,530, 417,662,287,625,311,519,
                263,635,139,658,192,517, 110,599,42,523,136,438,
                2,481,41,354,127,336, 31,324,37,202,176,241,
                107,190,144,99,250,163, 195,77,283,45,338,130)
        };
    }

    private static Path[] snail(){
        return new Path[]{
            contour(923,331, 935,256,908,218,898,210, 866,251,807,203,853,164,
                876,146,904,165,908,192, 952,237,951,270,958,332),
            contour(992,340, 1019,286,1054,229,1094,227, 1114,180,1188,230,1141,268,
                1121,290,1090,264,1090,246, 1058,262,1034,298,1020,361),
            contour(848,565, 741,419,839,296,952,310, 1011,318,1062,368,1076,435,
                1254,220,1626,483,1376,790, 1421,801,1466,850,1406,863,
                1242,882,1151,890,987,887, 849,909,765,819,844,679,
                819,686,794,646,817,618, 806,589,826,563,848,565)
        };
    }

    static final class Set {
        private final Bitmap[] sheets=new Bitmap[2];
        private final CompanionArt[] figures=new CompanionArt[4];
        private final MainActivity a;
        Set(MainActivity a){this.a=a;}
        CompanionArt get(int i){
            if(figures[i]!=null)return figures[i];
            int sheet=i/2;
            if(sheets[sheet]==null){
                String file=sheet==0?"mint-ember":"daisy-snail";
                try(InputStream in=a.getAssets().open("companions/"+file+".png")){
                    BitmapFactory.Options opts=new BitmapFactory.Options();opts.inSampleSize=2;
                    sheets[sheet]=BitmapFactory.decodeStream(in,null,opts);
                }catch(IOException ignored){ /* Text and controls stay accessible. */ }
            }
            return figures[i]=new CompanionArt(i,sheets[sheet]);
        }
    }

    private CompanionArt(int index,Bitmap image){
        kind=index;sheet=image;
        available=image!=null;
        parts=switch(index){case 0->mint();case 1->flame();case 2->daisy();default->snail();};
        if(image!=null){
            BitmapShader shader=new BitmapShader(image,Shader.TileMode.CLAMP,Shader.TileMode.CLAMP);
            Matrix scale=new Matrix();scale.setScale(1536f/image.getWidth(),1024f/image.getHeight());
            shader.setLocalMatrix(scale);wool.setShader(shader);
        }
        trim.setStrokeJoin(Paint.Join.ROUND);
    }

    private void part(Canvas c,int part,float angle,float x,float y,boolean rim) {
        c.save();c.rotate(angle,x,y);
        c.drawPath(parts[part],rim?trim:wool);
        c.restore();
    }

    private void pose(Canvas c,float t,boolean rim){
        float sway=(float)Math.sin(t);
        switch(kind){
            case 0 -> {
                part(c,0,0,0,0,rim);
                part(c,1,-5*sway,573,599,rim);
                part(c,2,2.1f*sway,385,800,rim);
            }
            case 1 -> {
                float flicker=4*sway+2*(float)Math.sin(t*3);
                part(c,0,flicker,1114,409,rim);
                part(c,1,0,0,0,rim);
            }
            case 2 -> {
                part(c,0,0,0,0,rim);
                part(c,1,4*sway,365,472,rim);
            }
            case 3 -> {
                part(c,0,10*sway,938,320,rim);
                part(c,1,-9*(float)Math.sin(2*t+.45f),1004,334,rim);
                part(c,2,0,0,0,rim);
            }
        }
    }

    private Path mintCheek;
    boolean feltHead(Canvas c,float t){
        if(!available)return false;
        if(kind==0){
            // Carry the leaf's own veins over the resting hand when both arms are active.
            // Keep the entire scalloped edge and point of the leaf visible above the collar.
            if(mintCheek==null)mintCheek=contour(138,587, 196,592,221,519,278,539,
                    326,558,304,629,281,671, 250,718,220,721,180,704, 163,681,132,631,138,587);
            c.save();c.rotate(2.1f*(float)Math.sin(t),385,800);
            c.drawPath(parts[2],wool);
            c.clipPath(parts[2]);c.clipPath(mintCheek);
            c.translate(686,32);c.scale(-.96f,.96f);
            c.drawRect(322,480,598,745,wool);c.restore();
        }
        else if(kind==2)part(c,1,4*(float)Math.sin(t),365,472,false);
        else pose(c,t,false);
        return true;
    }

    private Path bloomFace,leaf;
    private Paint blushPetals,violetPetals,pollen;

    private void botanical(){
        if(bloomFace!=null)return;
        bloomFace=contour(229,369, 229,294,294,230,369,226,
            450,222,516,276,517,346, 521,423,452,489,370,490,
            289,493,227,447,229,369);
        blushPetals=new Paint(wool);
        blushPetals.setColorFilter(new LightingColorFilter(0xffffc5ea,0xff060420));
        violetPetals=new Paint(wool);
        violetPetals.setColorFilter(new LightingColorFilter(0xffba9bf9,0xff030020));
        leaf=contour(513,617, 560,554,565,493,664,469, 640,556,641,570,513,617);
        pollen=new Paint(Paint.ANTI_ALIAS_FLAG);
        pollen.setShader(new RadialGradient(356,317,173,new int[]{0x28fff483,0x24e6a233,0x996c310a},
            new float[]{0,.54f,1},Shader.TileMode.CLAMP));
    }

    void gardenBloom(Canvas c,float x,float y,float diameter,int variant,float tilt){
        if(kind!=2 || !available || diameter<=0)return;
        botanical();
        float k=diameter/660f;
        c.save();c.translate(x,y);c.rotate(tilt);c.scale(k,k);c.translate(-373,-357);
        Paint petals=variant==1?blushPetals:variant==2?violetPetals:wool;
        c.drawPath(parts[1],petals);
        if(petals!=wool)c.drawPath(bloomFace,wool);
        c.restore();
    }

    void sprig(Canvas c,float x,float y,float angle,float scale){
        if(!available || kind!=2)return;
        botanical();
        c.save();c.translate(x,y);c.rotate(angle);c.scale(scale,scale);c.translate(-513,-617);
        c.drawPath(leaf,wool);c.restore();
    }

    // The small flower uses the same fibres as the companion's crown and leaves.
    void flower(Canvas c,float x,float y,float tilt){
        if(!available || kind!=2)return;
        botanical();
        c.save();c.translate(x,y);c.rotate(tilt);c.scale(.086f,.08f);c.translate(-373,-357);
        trim.setStyle(Paint.Style.STROKE);trim.setColor(0xfffef5da);trim.setStrokeWidth(18);
        c.drawPath(parts[1],trim);
        c.drawPath(parts[1],wool);
        c.save();c.clipPath(bloomFace);c.translate(373,357);c.scale(4,4);
        c.translate(-351,-290);c.drawRect(309,248,393,332,wool);c.restore();
        c.drawPath(bloomFace,pollen);
        trim.setStyle(Paint.Style.FILL);
        for(int i=1;i<=27;i++){
            double angle=i*2.40;float radius=21*(float)Math.sqrt(i);
            float dx=373+radius*(float)Math.cos(angle),dy=357+radius*(float)Math.sin(angle);
            trim.setColor(0x80672e08);c.drawCircle(dx,dy,7,trim);
            trim.setColor(0xbaffdc6d);c.drawCircle(dx-2,dy-4,6,trim);
        }
        c.restore();
    }

    void draw(Canvas c,int width,int height,float t){draw(c,width,height,t,-1);}

    private FeltFace face;
    void draw(Canvas c,int width,int height,float t,int emotion){
        draw(c,width,height,t,emotion,false);
    }

    void draw(Canvas c,int width,int height,float t,int emotion,boolean activeHands){
        if(!available){
            trim.setColor(QuietActivity.MOSS);trim.setTextSize(width*.19f);
            trim.setTextAlign(Paint.Align.CENTER);c.drawText(NAMES[kind],width*.5f,height*.6f,trim);return;
        }
        c.save();
        float size=Math.min(width/776f,height/HEIGHT[kind]);
        c.translate(width/2f, height*.5f+size*(HEIGHT[kind]/2-35));
        c.scale(size,size);
        c.translate(-CENTER[kind],-FLOOR[kind]);
        trim.setStyle(Paint.Style.FILL);trim.setColor(0x2858341d);
        float x=CENTER[kind],y=FLOOR[kind];
        float spread=kind==3?272:kind==1?190:136;
        c.drawOval(x-spread,y-13,x+spread,y+22,trim);
        trim.setStyle(Paint.Style.STROKE);trim.setStrokeWidth(18);trim.setColor(0xfffff6dc);
        if(kind==0 && activeHands){
            // The prop supplies the two animated mittens. Omit the idle hand against the cheek.
            part(c,0,0,0,0,true);
            part(c,2,2.1f*(float)Math.sin(t),385,800,true);
            part(c,0,0,0,0,false);
            feltHead(c,t);
        }else{
            pose(c,t,true);
            pose(c,t,false);
        }
        if(emotion>=0 && emotion!=4){
            if(face==null)face=new FeltFace(sheet,kind);
            face.draw(c,emotion,t);
        }
        if(kind==1){
            float heat=(float)Math.sin(t*2);
            trim.setStyle(Paint.Style.FILL);
            trim.setShader(new RadialGradient(1068,708,190+25*heat,
                Color.argb((int)(51+30*heat),255,255,194),0x00fffbb7,Shader.TileMode.CLAMP));
            c.drawCircle(1068,708,225,trim);
            trim.setShader(null);
            for(int i=0;i<3;i++){
                double phase=t+i*2.08;
                trim.setColor(Color.argb((int)(140+100*Math.sin(phase)),244,162,48));
                c.drawCircle(913+67*i,303-i*56+(float)Math.sin(phase)*17,10+(float)Math.cos(phase)*4,trim);
            }
        }
        c.restore();
    }

    Bitmap tile(){
        Bitmap icon=Bitmap.createBitmap(192,192,Bitmap.Config.ARGB_8888);
        draw(new Canvas(icon),192,192,0);
        return icon;
    }

    static final class Figure extends View {
        private final CompanionArt art;
        private final boolean moving;
        Figure(MainActivity a,int index,boolean moving){
            super(a);
            this.art=a.art.get(index);this.moving=moving;
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        }
        @Override protected void onDraw(Canvas c){
            boolean animate=moving && isShown() && hasWindowFocus() && ValueAnimator.areAnimatorsEnabled();
            float t=animate?(float)(2*Math.PI*(android.os.SystemClock.uptimeMillis()%4800)/4800.0):0;
            art.draw(c,getWidth(),getHeight(),t);
            if(animate)postInvalidateDelayed(50);
        }
        @Override public void onWindowFocusChanged(boolean focused){
            super.onWindowFocusChanged(focused);invalidate();
        }
    }
}
