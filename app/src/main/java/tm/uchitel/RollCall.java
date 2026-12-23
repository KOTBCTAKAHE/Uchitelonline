package tm.uchitel;

import android.content.SharedPreferences;
import android.graphics.Color;
import android.text.TextUtils;
import android.view.*;
import android.widget.*;
import java.util.*;

/** Перекличка: один ученик на экране и две большие кнопки. Каждая отметка сохраняется сразу. */
final class RollCall {
    final Journal a;
    final List<Pupil> pupils=new ArrayList<>();
    FrameLayout overlay;
    LinearLayout column;
    int index;
    boolean busy;
    View card;

    RollCall(Journal owner) { a=owner; }
    boolean showing() { return overlay!=null; }

    void show(FrameLayout stage) {
        for(Pupil p:a.pupils) if(p.group.equals(a.group)) pupils.add(p);
        if(pupils.isEmpty()) return;
        a.before.clear();
        overlay=new FrameLayout(a);
        overlay.setClickable(true);
        overlay.setBackgroundColor(a.PAPER);
        overlay.setElevation(a.dp(12));
        column=a.box(true);
        column.setGravity(Gravity.CENTER_HORIZONTAL);
        a.pad(column,16,12);
        overlay.addView(column,-1,-1);
        stage.addView(overlay,-1,-1);
        overlay.setAlpha(0f);
        overlay.animate().alpha(1).setDuration(180).start();
        draw();
    }
    void close() {
        if(overlay==null) return;
        ViewGroup parent=(ViewGroup)overlay.getParent();
        if(parent!=null) parent.removeView(overlay);
        overlay=null;
        a.before.clear();
        a.render();
    }
    void top(String text) {
        LinearLayout top=a.box(false);
        TextView where=a.label(a.group+" · урок "+a.lesson,16,a.INK,true);
        a.grow(top,where);
        top.addView(a.label(text,15,a.MUTED,true));
        a.gap(top,10);
        top.addView(a.iconButton(R.drawable.close,"Закрыть перекличку",Color.TRANSPARENT,a.MUTED,this::close),a.dp(48),a.dp(48));
        column.addView(top,-1,-2);
        a.gap(column,8);
        LinearLayout bar=a.box(false);
        a.paint(bar,a.LINE,3);
        View done=new View(a);
        a.paint(done,a.BLUE,3);
        bar.addView(done,new LinearLayout.LayoutParams(0,a.dp(6),index));
        bar.addView(new Space(a),new LinearLayout.LayoutParams(0,a.dp(6),pupils.size()-index));
        column.addView(bar,-1,a.dp(6));
    }
    void draw() {
        if(overlay==null) return;
        column.removeAllViews();
        if(index>=pupils.size()) {finish();return;}
        Pupil p=pupils.get(index);
        top((index+1)+" из "+pupils.size());
        busy=false;
        LinearLayout middle=a.box(true);
        middle.setGravity(Gravity.CENTER);
        FrameLayout space=new FrameLayout(a);
        a.paint(middle,a.CARD,28);
        a.pad(middle,18,14);
        TextView face=a.avatar(p,96);
        face.setTextSize(38);
        face.setClickable(false);
        middle.addView(face);
        a.gap(middle,18);
        TextView name=a.title(p.name,30);
        name.setGravity(Gravity.CENTER);
        name.setMaxLines(3);
        name.setEllipsize(TextUtils.TruncateAt.END);
        middle.addView(name,-1,-2);
        a.gap(middle,10);
        int reason=a.reason(p);
        boolean late=a.late(p);
        TextView now=a.label(a.excuse(p)>0?a.excuseText(p):reason==0?"Сейчас: нет в школе":reason>0?"Сейчас: нет на уроке":late?"Сейчас: опоздал":"",15,
            reason==0?a.RED:reason>0?a.AMBER:a.BLUE,true);
        now.setGravity(Gravity.CENTER);
        middle.addView(now,-1,-2);
        if(index==0) {
            a.gap(middle,14);
            TextView swipe=a.label("Смахните вправо — здесь, влево — нет",14,a.MUTED,false);
            swipe.setGravity(Gravity.CENTER);
            middle.addView(swipe,-1,-2);
        }
        space.addView(middle,-1,-1);
        a.gap(column,10);
        column.addView(space,new LinearLayout.LayoutParams(-1,0,1));
        a.gap(column,12);
        card=middle;
        drag(middle,p);
        middle.setAlpha(0f);
        middle.setScaleX(.94f);
        middle.setScaleY(.94f);
        middle.animate().alpha(1).scaleX(1).scaleY(1).setDuration(180).start();
        LinearLayout answers=a.box(false);
        answers.addView(answer("Нет",a.WHITE,a.PRIMARY,p,1),new LinearLayout.LayoutParams(0,a.dp(104),1));
        a.gap(answers,12);
        answers.addView(answer("Здесь",a.INK,a.TILE,p,0),new LinearLayout.LayoutParams(0,a.dp(104),1));
        column.addView(answers,-1,-2);
        a.gap(column,12);
        LinearLayout extra=a.box(false);
        TextView back=a.button("‹ Назад",Color.TRANSPARENT,a.BLUE,()->{if(index>0){index--;draw();}});
        back.setEnabled(index>0);
        back.setAlpha(index>0?1f:.4f);
        TextView lateButton=a.button("Опоздал",Color.TRANSPARENT,a.INK,()->answer(p,3));
        TextView skip=a.button("Дальше ›",Color.TRANSPARENT,a.BLUE,()->{index++;draw();});
        skip.setContentDescription(L.t("Дальше, не меняя отметку"));
        for(TextView b:new TextView[]{back,lateButton,skip}) {
            if(b!=back) a.gap(extra,8);
            a.single(b,50);
            a.pad(b,4,8);
            a.grow(extra,b);
        }
        column.addView(extra,-1,-2);
        overlay.announceForAccessibility(p.name);
    }
    TextView answer(String text,int ink,int back,Pupil p,int mode) {
        TextView b=a.button(text,back,ink,()->fly(p,mode));
        b.setTextSize(24);
        return b;
    }
    /** Карточка улетает в сторону ответа, затем отметка сохраняется. */
    void fly(Pupil p,int mode) {
        if(busy) return;
        if(!android.animation.ValueAnimator.areAnimatorsEnabled()) {answer(p,mode);return;}
        busy=true;
        int side=mode==1?-1:1;
        card.animate().cancel();
        card.animate().translationX(side*column.getWidth()).rotation(side*9).alpha(0).setDuration(170)
            .withEndAction(()->{if(showing()) answer(p,mode);}).start();
    }
    @android.annotation.SuppressLint("ClickableViewAccessibility")
    void drag(View v,Pupil p) {
        float[] from=new float[1];
        v.setOnTouchListener((view,e)->{
            if(busy) return true;
            float dx=e.getRawX()-from[0], limit=a.dp(90);
            switch(e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN -> {from[0]=e.getRawX();view.animate().cancel();view.setAlpha(1);view.setScaleX(1);view.setScaleY(1);}
                case MotionEvent.ACTION_MOVE -> {
                    view.setTranslationX(dx);
                    view.setRotation(dx/view.getWidth()*12);
                    // Цвет подсказывает, что будет, если отпустить.
                    a.paint(view,dx<-limit?a.TINT:dx>limit?a.TILE:a.CARD,28);
                }
                case MotionEvent.ACTION_UP,MotionEvent.ACTION_CANCEL -> {
                    if(e.getActionMasked()==MotionEvent.ACTION_UP&&Math.abs(dx)>limit) fly(p,dx<0?1:0);
                    else {
                        a.paint(view,a.CARD,28);
                        view.animate().translationX(0).rotation(0).setDuration(260)
                            .setInterpolator(new android.view.animation.OvershootInterpolator(1.6f)).start();
                    }
                }
            }
            return true;
        });
    }
    void answer(Pupil p,int mode) {
        // Если урок сменился, syncLesson сам закроет перекличку и предупредит учителя.
        if(a.syncLesson()) {a.render();return;}
        int reason=a.reason(p), change=mode;
        if(mode==1&&reason>=0) change=-1;
        if(mode==0) change=reason==0?(a.lesson>1?4:5):reason>0||a.late(p)?0:-1;
        if(change>=0) {
            SharedPreferences.Editor edit=a.db.edit();
            a.changeMark(edit,p,change,a.lesson);
            edit.apply();
        }
        column.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
        index++;
        draw();
    }
    void finish() {
        top("Готово");
        List<String> away=new ArrayList<>();
        for(Pupil p:pupils) if(a.absent(p)) away.add(p.name);
        ScrollView viewport=new ScrollView(a);
        viewport.setFillViewport(true);
        LinearLayout body=a.box(true);
        body.setGravity(Gravity.CENTER);
        if(away.isEmpty()) {
            body.addView(new Check(a,a.PRIMARY,a.WHITE),a.dp(112),a.dp(112));
            a.gap(body,20);
        }
        TextView head=a.title(away.isEmpty()?"Все на месте":(pupils.size()-away.size())+" из "+pupils.size()+" на месте",28);
        head.setGravity(Gravity.CENTER);
        body.addView(head,-1,-2);
        if(!away.isEmpty()) {
            a.gap(body,14);
            LinearLayout list=a.card();
            list.addView(a.label("Отсутствуют",14,a.MUTED,true));
            for(String name:away) {a.gap(list,8);list.addView(a.label(name,17,a.INK,true));}
            body.addView(list,-1,-2);
        }
        viewport.addView(body);
        column.addView(viewport,new LinearLayout.LayoutParams(-1,0,1));
        a.gap(column,10);
        boolean sms=!a.packets(false,false).isEmpty();
        if(sms) {
            column.addView(a.button("Проверить SMS родителям",a.PRIMARY,a.WHITE,()->{close();a.review();}),-1,a.dp(56));
            a.gap(column,8);
        }
        column.addView(a.button("Вернуться в журнал",sms?Color.TRANSPARENT:a.PRIMARY,sms?a.BLUE:a.WHITE,this::close),-1,a.dp(56));
        a.gap(column,8);
        column.addView(a.button("‹ Назад к ученикам",a.PAPER,a.MUTED,()->{index=pupils.size()-1;draw();}),-1,-2);
    }
}
