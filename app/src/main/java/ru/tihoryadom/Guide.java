package ru.tihoryadom;

import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.*;
import android.text.method.TransformationMethod;
import android.view.*;
import android.widget.*;

/** Reusable instruction paper and a single band of secondary controls. */
final class Guide {
    private Guide(){}
    static TextView note(MainActivity a,String title,String body){
        LinearLayout paper=new LinearLayout(a);
        paper.setOrientation(LinearLayout.VERTICAL);
        paper.setBackground(new Paper(a));
        paper.setPadding(a.dp(19),a.dp(28),a.dp(29),a.dp(21));
        if(title!=null){
            TextView heading=new TextView(a);
            heading.setText(title);heading.setTextColor(0xff303c24);heading.setTextSize(25);
            heading.setTypeface(Typeface.SERIF,Typeface.BOLD);
            heading.setTag("note-title");
            heading.setPadding(0,0,0,a.dp(7));
            if(android.os.Build.VERSION.SDK_INT>=28)heading.setAccessibilityHeading(true);
            paper.addView(heading,-1,-2);
        }
        TextView t=new TextView(a);
        t.setText(body);t.setTextColor(0xff272921);t.setTextSize(21);
        t.setLineSpacing(0,1.10f);
        t.setHyphenationFrequency(android.text.Layout.HYPHENATION_FREQUENCY_NONE);
        paper.addView(t,-1,-2);
        a.add(paper,-2);
        return t;
    }

    private static String compact(String s){
        return switch(s){
            case "Повторить подсказку","Повторить" -> "Повтор";
            case "Пропустить шаг","Пропустить деталь","Пропустить зону" -> "Пропуск";
            case "Пропустить задержку" -> "Выдох";
            case "Приостановить","Пауза в озвучке" -> "Пауза";
            case "Закончить сейчас","Закончить","Завершить упражнение" -> "Завершить";
            case "Выйти из практики" -> "Выйти";
            case "Продолжить" -> "Продолжить";
            case "Написать сообщение" -> "Написать";
            case "Завершить без записи" -> "Без записи";
            case "Выбрать другое чувство" -> "К чувствам";
            case "Сохранить для встречи и завершить","Сохранить для психолога" -> "Сохранить";
            case "Показать область" -> "Подсказка";
            case "Показать цифру" -> "Где цифра?";
            case "Ещё одна сетка" -> "Дальше";
            default -> s;
        };
    }

    static void rail(MainActivity a,Button... buttons){
        HorizontalScrollView area=new HorizontalScrollView(a);
        area.setTag("practice-controls");
        area.setFillViewport(true);
        area.setHorizontalScrollBarEnabled(false);
        area.setBackground(a.shape(0xf4eee8d6,17,0x40596944));
        area.setClipToOutline(true);
        LinearLayout strip=new LinearLayout(a);
        strip.setGravity(Gravity.CENTER_VERTICAL);
        strip.setBaselineAligned(false);
        GradientDrawable divider=new GradientDrawable();
        divider.setSize(a.dp(1),a.dp(25));
        divider.setColor(0x70677150);
        strip.setDividerDrawable(divider);
        strip.setShowDividers(LinearLayout.SHOW_DIVIDER_MIDDLE);
        strip.setDividerPadding(a.dp(11));
        area.addView(strip,-2,-2);
        for(Button b:buttons){
            if(b.getParent()!=null)((ViewGroup)b.getParent()).removeView(b);
            b.setStateListAnimator(null);
            b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x44637c4a),
                a.shape(Color.TRANSPARENT,12,0),null));
            b.setPadding(a.dp(5),0,a.dp(5),0);
            b.setTextColor(new ColorStateList(new int[][]{{-android.R.attr.state_enabled},{}},new int[]{0xff797968,0xff353f2b}));
            b.setMinWidth(a.dp(54));b.setMinimumWidth(a.dp(54));
            b.setMinHeight(a.dp(48));b.setMinimumHeight(a.dp(48));
            b.setGravity(Gravity.CENTER);b.setTextSize(14);b.setLetterSpacing(0);
            b.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
            b.setMaxLines(1);
            // Preserve full action names for speech, including when a timer changes a label.
            b.setTransformationMethod(new TransformationMethod(){
                public CharSequence getTransformation(CharSequence text,View v){
                    String source=text==null?"":text.toString();
                    v.setContentDescription(source);
                    return compact(source);
                }
                public void onFocusChanged(View v,CharSequence s,boolean f,int d,Rect r){}
            });
            strip.addView(b,new LinearLayout.LayoutParams(-2,-2,1));
        }
        a.add(area,-2);
    }

    static final class Paper extends Drawable {
        private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path sheet=new Path(),tape=new Path();
        private final float d;

        Paper(MainActivity a){d=a.getResources().getDisplayMetrics().density;}
        @Override public void draw(Canvas c){
            float w=getBounds().width()/d,h=getBounds().height()/d;
            c.save();c.scale(d,d);
            p.setStyle(Paint.Style.FILL);
            p.setColor(0x19625135);c.drawRoundRect(4,17,w-3,h-2,10,10,p);
            p.setColor(0x25534124);c.drawRoundRect(3,14,w-4,h-4,9,9,p);
            sheet.rewind();sheet.setFillType(Path.FillType.EVEN_ODD);
            sheet.addRoundRect(1,11,w-5,h-7,8,8,Path.Direction.CW);
            for(float y=29;y<h-16;y+=24)
                sheet.addRoundRect(w-19,y-4,w-10,y+4,2,2,Path.Direction.CW);
            p.setColor(0xfffffaf0);c.drawPath(sheet,p);
            p.setColor(0x0e896541);p.setStrokeWidth(.8f);
            for(float y=29;y<h-15;y+=24)c.drawLine(13,y,w-24,y,p);
            c.rotate(-3,w/2,13);
            float l=w*.30f,r=w*.70f;
            tape.rewind();tape.moveTo(l,3);tape.lineTo(r,3);
            for(int i=1;i<=9;i++)tape.lineTo(r-2*(i%2),3+i*2);
            tape.lineTo(l,21);
            for(int i=1;i<=9;i++)tape.lineTo(l+2*(i%2),21-i*2);
            tape.close();
            p.setColor(0xe4a2a257);c.drawPath(tape,p);
            p.setColor(0x20fff4b0);
            for(float y=5;y<21;y+=3)c.drawLine(l+2,y,r-2,y+.6f,p);
            c.restore();
        }
        @Override public void setAlpha(int a){}
        @Override public void setColorFilter(ColorFilter f){}
        @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
    }
}
