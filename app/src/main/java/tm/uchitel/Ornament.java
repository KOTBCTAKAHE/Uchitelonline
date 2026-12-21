package tm.uchitel;

import android.content.Context;
import android.graphics.*;
import android.view.View;

/** Полоса с геометрическим ковровым узором: ступенчатые ромбы и треугольники по краям. */
final class Ornament extends View {
    final Paint brush=new Paint();
    final Path shape=new Path();
    final int back,main,accent;
    Ornament(Context context,int back,int main,int accent) {
        super(context);
        this.back=back; this.main=main; this.accent=accent;
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        brush.setAntiAlias(true);
    }
    void diamond(Canvas c,float x,float y,float r,int color) {
        shape.reset();
        shape.moveTo(x,y-r); shape.lineTo(x+r,y); shape.lineTo(x,y+r); shape.lineTo(x-r,y); shape.close();
        brush.setColor(color);
        c.drawPath(shape,brush);
    }
    @Override protected void onDraw(Canvas c) {
        float w=getWidth(), h=getHeight();
        if(w<=0||h<=0) return;
        c.drawColor(back);
        int count=Math.max(1,Math.round(w/(h*1.25f)));
        float step=w/count, mid=h/2;
        for(int i=0;i<count;i++) {
            float x=step*(i+.5f);
            diamond(c,x,mid,h*.40f,main);
            diamond(c,x,mid,h*.25f,back==0?accent:back);
            diamond(c,x,mid,h*.13f,main);
        }
        brush.setColor(accent);
        for(int i=0;i<=count;i++) {
            float x=step*i, r=h*.2f;
            shape.reset();
            shape.moveTo(x-r,0); shape.lineTo(x+r,0); shape.lineTo(x,r); shape.close();
            shape.moveTo(x-r,h); shape.lineTo(x+r,h); shape.lineTo(x,h-r); shape.close();
            c.drawPath(shape,brush);
        }
    }
}
