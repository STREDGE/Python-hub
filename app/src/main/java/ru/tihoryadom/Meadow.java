package ru.tihoryadom;

import android.content.Context;
import android.graphics.*;
import android.view.View;

/** Full-bleed botanical stationery. The original photograph-style art contains no text. */
final class Meadow extends View {
    private static Bitmap background;
    private final Paint brush = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final boolean flowers;
    private final RectF target = new RectF();
    private final Path clip = new Path();

    Meadow(Context c, boolean flowers) {
        super(c);
        this.flowers = flowers;
        if (background == null) background = BitmapFactory.decodeResource(getResources(), R.drawable.botanical);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    @Override protected void onDraw(Canvas canvas) {
        float w=getWidth(), h=getHeight();
        if (w<=0 || h<=0) return;
        canvas.drawColor(0xfff6eade);
        if (flowers) {
            float radius = 22*getResources().getDisplayMetrics().density;
            clip.rewind();
            clip.addRoundRect(0,0,w,h,radius,radius,Path.Direction.CW);
            canvas.clipPath(clip);
        }
        float scale = Math.max(w/background.getWidth(),h/background.getHeight());
        float dw = scale*background.getWidth(), dh = scale*background.getHeight();
        float left=(w-dw)*.5f;
        float top=flowers ? h-dh : (h-dh)*.47f;
        target.set(left,top,left+dw,top+dh);
        canvas.drawBitmap(background,null,target,brush);
        if(!flowers) canvas.drawColor(0x24fff8ef);
    }
}
