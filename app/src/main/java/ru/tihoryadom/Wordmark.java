package ru.tihoryadom;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.view.View;

/** One optical size for the sprig and its word, scaled together for phone and print. */
final class Wordmark extends View {
    private final String name;

    Wordmark(Context context) {
        super(context);
        name = context.getString(R.string.app_name);
        setContentDescription(name);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
    }

    @Override protected void onDraw(Canvas c) {
        float width = Math.min(getWidth() - getPaddingLeft()-getPaddingRight(), getHeight()*2.2f);
        if (width > 0) drawMark(c, name, getPaddingLeft()+width/2, getHeight()/2f, width);
    }

    static void drawMark(Canvas c, String name, float x, float y, float width) {
        c.save();
        c.translate(x,y);
        c.scale(width/240f,width/240f);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
        p.setColor(0xff485634);
        p.setTypeface(Typeface.create(Typeface.SERIF, Typeface.NORMAL));
        p.setTextSize(60);
        p.setTextSize(60 * 174 / p.measureText(name));
        p.setShadowLayer(5,0,1,0xaffff4da);
        c.drawText(name,-56,19,p);
        p.clearShadowLayer();

        Path twig = new Path();
        twig.moveTo(-107,27);
        twig.quadTo(-102,6,-77,-23);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(3.2f);
        p.setStyle(Paint.Style.STROKE);
        c.drawPath(twig,p);
        p.setStyle(Paint.Style.FILL);
        Path leaves = new Path();
        leaves.moveTo(-100,14);
        leaves.cubicTo(-98,0,-85,-5,-65,0);
        leaves.cubicTo(-76,14,-89,19,-100,14);
        leaves.moveTo(-89,-8);
        leaves.cubicTo(-91,-21,-81,-32,-65,-32);
        leaves.cubicTo(-70,-18,-77,-10,-89,-8);
        c.drawPath(leaves,p);
        leaves.rewind();
        leaves.moveTo(-99,9);
        leaves.cubicTo(-116,5,-120,-9,-117,-24);
        leaves.cubicTo(-101,-16,-98,-6,-99,9);
        p.setColor(0xff7c8849);
        c.drawPath(leaves,p);
        p.setColor(0xffb77939);
        c.drawCircle(-98,-26,5.6f,p);
        c.restore();
    }
}
