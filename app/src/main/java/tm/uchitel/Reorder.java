package tm.uchitel;

import android.graphics.Color;
import android.text.TextUtils;
import android.view.*;
import android.widget.*;
import java.util.*;

/** Свой порядок учеников в классе: перетащить за ручку или выбрать номер места. Сохраняется сразу. */
final class Reorder {
    final Journal a;
    final String group;
    final List<Pupil> pupils=new ArrayList<>();
    final Map<Pupil,View> rows=new HashMap<>();
    final Map<Pupil,TextView> numbers=new HashMap<>();
    FrameLayout overlay,area;
    ScrollView scroll;
    final int height;
    boolean moved;
    // Перетаскивание
    Pupil held;
    float grab,fingerY;
    final Runnable creep=new Runnable() {
        @Override public void run() {
            if(held==null||overlay==null) return;
            int[] at=new int[2];
            scroll.getLocationOnScreen(at);
            float y=fingerY-at[1], edge=a.dp(64);
            int step=y<edge?-a.dp(9):y>scroll.getHeight()-edge?a.dp(9):0;
            if(step!=0) {scroll.scrollBy(0,step);follow();}
            scroll.postOnAnimation(this);
        }
    };

    Reorder(Journal owner) { a=owner; group=a.group; height=a.dp(a.big?64:56); }
    boolean showing() { return overlay!=null; }

    void show(FrameLayout stage) {
        for(Pupil p:a.pupils) if(p.group.equals(group)) pupils.add(p);
        overlay=new FrameLayout(a);
        overlay.setClickable(true);
        overlay.setBackgroundColor(a.PAPER);
        overlay.setElevation(a.dp(12));
        LinearLayout column=a.box(true);
        a.pad(column,14,10);
        LinearLayout top=a.box(false);
        a.grow(top,a.title("Порядок учеников",22));
        top.addView(a.iconButton(R.drawable.close,"Закрыть",Color.TRANSPARENT,a.MUTED,this::close),a.dp(48),a.dp(48));
        column.addView(top,-1,-2);
        TextView hint=a.label("Перетащите ученика за полоски справа. Или нажмите на имя и выберите номер.",14,a.MUTED,false);
        hint.setLineSpacing(a.dp(2),1);
        column.addView(hint,-1,-2);
        a.gap(column,8);
        scroll=new ScrollView(a);
        area=new FrameLayout(a);
        // ScrollView не учитывает заданную высоту содержимого, только минимальную.
        area.setMinimumHeight(height*pupils.size());
        scroll.addView(area,-1,-2);
        for(Pupil p:pupils) area.addView(row(p),-1,height);
        column.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        a.gap(column,10);
        LinearLayout bottom=a.box(false);
        TextView abc=a.button("По алфавиту",a.TILE,a.INK,this::alphabet);
        abc.setMinHeight(a.dp(54));
        a.grow(bottom,abc);
        a.gap(bottom,8);
        TextView done=a.button("Готово",a.PRIMARY,a.WHITE,this::close);
        done.setMinHeight(a.dp(54));
        a.grow(bottom,done);
        column.addView(bottom,-1,-2);
        overlay.addView(column,-1,-1);
        stage.addView(overlay,-1,-1);
        place(false);
        overlay.setAlpha(0f);
        overlay.animate().alpha(1).setDuration(180).start();
    }
    void close() {
        if(overlay==null) return;
        held=null;
        scroll.removeCallbacks(creep);
        ViewGroup parent=(ViewGroup)overlay.getParent();
        if(parent!=null) parent.removeView(overlay);
        overlay=null;
        a.render();
        if(moved) a.snack("Порядок сохранён",null);
    }
    @android.annotation.SuppressLint("ClickableViewAccessibility")
    View row(Pupil p) {
        LinearLayout row=a.box(false);
        row.setBackgroundColor(a.PAPER);
        TextView number=a.label("",15,a.BLUE,true);
        number.setGravity(Gravity.CENTER);
        row.addView(number,a.dp(34),-2);
        a.gap(row,6);
        TextView name=a.label(p.name,17,a.INK,true);
        name.setMaxLines(2);
        name.setEllipsize(TextUtils.TruncateAt.END);
        name.setGravity(Gravity.CENTER_VERTICAL);
        name.setOnClickListener(v->choose(p));
        row.addView(name,new LinearLayout.LayoutParams(0,-1,1));
        ImageView handle=a.art(R.drawable.drag);
        handle.setColorFilter(a.MUTED);
        handle.setScaleType(ImageView.ScaleType.CENTER);
        handle.setOnTouchListener((v,e)->drag(p,e));
        row.addView(handle,a.dp(56),-1);
        rows.put(p,row);
        numbers.put(p,number);
        return row;
    }
    boolean drag(Pupil p,MotionEvent e) {
        View row=rows.get(p);
        fingerY=e.getRawY();
        switch(e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN -> {
                if(held!=null) return false;
                held=p;
                // Иначе список начнёт прокручиваться вместо перетаскивания.
                scroll.requestDisallowInterceptTouchEvent(true);
                row.animate().cancel();
                grab=inArea()-row.getTranslationY();
                a.paint(row,a.TINT,14);
                row.setElevation(a.dp(8));
                row.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                scroll.postOnAnimation(creep);
            }
            case MotionEvent.ACTION_MOVE -> {if(held==p) follow();}
            case MotionEvent.ACTION_UP,MotionEvent.ACTION_CANCEL -> {
                if(held!=p) return true;
                held=null;
                scroll.removeCallbacks(creep);
                row.setElevation(0);
                row.setBackgroundColor(a.PAPER);
                place(true);
                save();
            }
        }
        return true;
    }
    float inArea() {
        int[] at=new int[2];
        area.getLocationOnScreen(at);
        return fingerY-at[1];
    }
    void follow() {
        View row=rows.get(held);
        float y=Math.max(0,Math.min(height*(pupils.size()-1f),inArea()-grab));
        row.setTranslationY(y);
        int from=pupils.indexOf(held), to=Math.round(y/height);
        if(from==to) return;
        pupils.remove(from);
        pupils.add(to,held);
        row.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
        place(true);
    }
    /** Ставит строки по местам. Та, что под пальцем, движется сама. */
    void place(boolean smooth) {
        for(int i=0;i<pupils.size();i++) {
            Pupil p=pupils.get(i);
            numbers.get(p).setText(""+(i+1));
            if(p==held) continue;
            View row=rows.get(p);
            float y=i*(float)height;
            row.animate().cancel();
            if(smooth) row.animate().translationY(y).setDuration(150).start(); else row.setTranslationY(y);
        }
    }
    void choose(Pupil p) {
        if(held!=null) return;
        String[] places=new String[pupils.size()];
        for(int i=0;i<places.length;i++) places[i]=(i+1)+"  ·  "+pupils.get(i).name;
        new Panel.Builder(a).icon(R.drawable.sort).setTitle("На какое место?")
            .setSingleChoiceItems(places,pupils.indexOf(p),(d,i)->{
                d.dismiss();
                if(!showing()||pupils.indexOf(p)==i) return;
                pupils.remove(p);
                pupils.add(i,p);
                place(true);
                save();
                scroll.smoothScrollTo(0,Math.max(0,i*height-scroll.getHeight()/2));
            }).setNegativeButton("Отмена",null).show();
    }
    void save() {
        StringBuilder ids=new StringBuilder();
        for(Pupil p:pupils) ids.append(ids.length()==0?"":",").append(p.id);
        String key="order/"+group;
        if(ids.toString().equals(a.db.getString(key,""))) return;
        // Строку взяли и вернули на место: свой порядок не создаём.
        List<Pupil> now=new ArrayList<>();
        for(Pupil p:a.pupils) if(p.group.equals(group)) now.add(p);
        if(now.equals(pupils)) return;
        a.db.edit().putString(key,ids.toString()).apply();
        a.sortPupils();
        moved=true;
    }
    void alphabet() {
        if(!a.db.contains("order/"+group)) {a.toast("Ученики уже по алфавиту");return;}
        new Panel.Builder(a).icon(R.drawable.sort).setTitle("Вернуть порядок по алфавиту?")
            .setMessage("Ваш порядок для этого класса будет удалён.")
            .setNegativeButton("Отмена",null).setPositiveButton("По алфавиту",(d,i)->{
                a.db.edit().remove("order/"+group).apply();
                a.sortPupils();
                moved=true;
                if(!showing()) return;
                pupils.clear();
                for(Pupil p:a.pupils) if(p.group.equals(group)) pupils.add(p);
                place(true);
            }).show();
    }
}
