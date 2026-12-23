package tm.uchitel;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.*;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

/** Ковровый медальон на заставке: ромбы и ступени расходятся из центра. */
final class Medallion extends View {
    final Paint brush=new Paint(Paint.ANTI_ALIAS_FLAG);
    final Path shape=new Path();
    float open=1;
    Medallion(Context context) {
        super(context);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }
    void play() {
        open=0;
        ValueAnimator a=ValueAnimator.ofFloat(0,1);
        a.setDuration(1150);
        a.setInterpolator(new DecelerateInterpolator(1.6f));
        a.addUpdateListener(v->{open=(float)v.getAnimatedValue();invalidate();});
        a.start();
    }
    float part(float from) { return Math.max(0,Math.min(1,(open-from)/(1-from))); }
    /** Ступенчатый ромб из одинаковых клеток, как узел в ковре. */
    void stepped(Canvas c,float x,float y,float r,int steps,int color) {
        if(r<=0) return;
        float cell=r/steps;
        brush.setColor(color);
        for(int i=0;i<steps;i++) {
            float half=(steps-i)*cell, off=i*cell;
            c.drawRect(x-half,y+off,x+half,y+off+cell+.5f,brush);
            c.drawRect(x-half,y-off-cell-.5f,x+half,y-off,brush);
        }
    }
    @Override protected void onDraw(Canvas c) {
        float x=getWidth()/2f, y=getHeight()/2f, r=Math.min(x,y);
        stepped(c,x,y,r*part(0),10,Journal.CREAM);
        stepped(c,x,y,r*.88f*part(.08f),10,Journal.WOOL);
        stepped(c,x,y,r*.74f*part(.16f),8,Journal.GOLD);
        stepped(c,x,y,r*.6f*part(.24f),8,Journal.WOOL);
        stepped(c,x,y,r*.44f*part(.34f),6,Journal.CREAM);
        // Раскрытая книга в середине
        float k=r*.21f*part(.5f);
        if(k<=0) return;
        for(int side=-1;side<=1;side+=2) {
            shape.reset();
            shape.moveTo(x,y-k*.45f);
            shape.quadTo(x+side*k*.6f,y-k*.95f,x+side*k*1.15f,y-k*.55f);
            shape.lineTo(x+side*k*1.15f,y+k*.6f);
            shape.quadTo(x+side*k*.6f,y+k*.2f,x,y+k*.75f);
            shape.close();
            brush.setColor(side<0?Journal.WOOL:0xff9c3440);
            c.drawPath(shape,brush);
        }
    }
}
