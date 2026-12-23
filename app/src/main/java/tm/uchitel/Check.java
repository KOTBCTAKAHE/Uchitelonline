package tm.uchitel;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.*;
import android.view.View;

/** Галочка, которая рисуется одной линией. */
final class Check extends View {
    final Paint brush=new Paint(Paint.ANTI_ALIAS_FLAG);
    final int back,ink;
    float drawn;
    Check(Context context,int back,int ink) {
        super(context);
        this.back=back; this.ink=ink;
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        brush.setStrokeCap(Paint.Cap.ROUND);
        brush.setStrokeJoin(Paint.Join.ROUND);
        if(!ValueAnimator.areAnimatorsEnabled()) {drawn=1;return;}
        ValueAnimator a=ValueAnimator.ofFloat(0,1);
        a.setDuration(620);
        a.addUpdateListener(v->{drawn=(float)v.getAnimatedValue();invalidate();});
        a.start();
    }
    @Override protected void onDraw(Canvas c) {
        float s=getWidth(), grow=Math.min(1,drawn/.35f);
        brush.setStyle(Paint.Style.FILL);
        brush.setColor(back);
        c.drawCircle(s/2,s/2,s/2*grow,brush);
        float t=Math.max(0,(drawn-.3f)/.7f);
        if(t<=0) return;
        Path line=new Path();
        line.moveTo(s*.29f,s*.52f);
        float a=Math.min(1,t/.35f), b=Math.max(0,(t-.35f)/.65f);
        line.lineTo(s*(.29f+.14f*a),s*(.52f+.14f*a));
        if(b>0) line.lineTo(s*(.43f+.28f*b),s*(.66f-.31f*b));
        brush.setStyle(Paint.Style.STROKE);
        brush.setStrokeWidth(s*.075f);
        brush.setColor(ink);
        c.drawPath(line,brush);
    }
}
