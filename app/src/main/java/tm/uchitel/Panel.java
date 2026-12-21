package tm.uchitel;

import android.app.Dialog;
import android.content.DialogInterface;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import java.util.*;

final class Panel extends Dialog {
    private final Journal a;
    private final Builder spec;
    private final Map<Integer,Button> actions=new HashMap<>();
    private View content;
    private final int accent, surface;

    static final class Builder {
        final Journal owner;
        String title="Выберите вариант", message;
        int symbol=R.drawable.journal, selected=-1;
        String[] choices;
        DialogInterface.OnClickListener onChoice;
        final Map<Integer,String> labels=new HashMap<>();
        final Map<Integer,DialogInterface.OnClickListener> clicks=new HashMap<>();
        View view;
        Builder(Journal owner) {this.owner=owner;}
        Builder icon(int id){symbol=id;return this;}
        Builder setTitle(String value){title=value;return this;}
        Builder setMessage(String value){message=value;return this;}
        Builder setView(View value){view=value;return this;}
        Builder setItems(String[] list,DialogInterface.OnClickListener click){
            choices=list;onChoice=click;return this;
        }
        Builder setSingleChoiceItems(String[] list,int index,DialogInterface.OnClickListener click){
            selected=index;return setItems(list,click);
        }
        private Builder action(int id,String text,DialogInterface.OnClickListener click){
            labels.put(id,text);clicks.put(id,click);return this;
        }
        Builder setPositiveButton(String label,DialogInterface.OnClickListener click){return action(-1,label,click);}
        Builder setNegativeButton(String label,DialogInterface.OnClickListener click){return action(-2,label,click);}
        Builder setNeutralButton(String label,DialogInterface.OnClickListener click){return action(-3,label,click);}
        Panel create(){return new Panel(this);}
        Panel show(){Panel p=create();p.show();return p;}
    }
    private Panel(Builder b){
        super(b.owner,b.owner.dark?android.R.style.Theme_Material_Dialog_NoActionBar:android.R.style.Theme_Material_Light_Dialog_NoActionBar);
        spec=b; a=b.owner;content=b.view;
        accent=a.dark?0xff78b0ff:0xff2464ce;
        surface=a.CARD;
        setCanceledOnTouchOutside(true);
    }
    void setView(View v){content=v;}
    Button getButton(int id){return actions.get(id);}
    private void background(View v,int color,int radius){
        GradientDrawable shape=new GradientDrawable();
        shape.setColor(color);shape.setCornerRadius(a.dp(radius));
        v.setBackground(new RippleDrawable(ColorStateList.valueOf(0x223979ed),shape,null));
    }
    @Override protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        Window win=getWindow();
        win.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        win.setDimAmount(.38f);
        win.setGravity(Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL);
        win.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE|WindowManager.LayoutParams.SOFT_INPUT_STATE_HIDDEN);
        win.setWindowAnimations(R.style.PanelMotion);
        LinearLayout shell=new LinearLayout(a) {
            @Override protected void onMeasure(int widthSpec,int heightSpec) {
                int limit=(int)(getResources().getDisplayMetrics().heightPixels*.92);
                if(MeasureSpec.getMode(heightSpec)!=MeasureSpec.UNSPECIFIED)
                    limit=Math.min(limit,MeasureSpec.getSize(heightSpec));
                super.onMeasure(widthSpec,MeasureSpec.makeMeasureSpec(limit,MeasureSpec.AT_MOST));
            }
        };
        shell.setOrientation(LinearLayout.VERTICAL);
        shell.setPadding(0,a.dp(8),0,a.dp(15));
        a.paint(shell,surface,26);
        shell.setClipToOutline(true);
        View handle=new View(a);
        a.paint(handle,a.dark?0xff464f5f:0xffdce0e8,5);
        LinearLayout.LayoutParams grip=new LinearLayout.LayoutParams(a.dp(38),a.dp(4));
        grip.gravity=Gravity.CENTER_HORIZONTAL;
        shell.addView(handle,grip);
        LinearLayout header=a.box(false);
        a.pad(header,16,12);
        boolean danger="Удалить".equals(spec.labels.get(-1));
        ImageView badge=a.art(danger?R.drawable.trash:spec.symbol);
        a.paint(badge,danger?a.ROSE:a.TINT,13);
        badge.setColorFilter(danger?a.RED:accent);
        a.pad(badge,9,9);
        header.addView(badge,a.dp(40),a.dp(40));
        a.gap(header,11);
        TextView heading=a.label(spec.title,20,a.INK,true);
        heading.setTypeface(Typeface.DEFAULT_BOLD);
        heading.setTextSize(19);
        heading.setLetterSpacing(-.024f);
        heading.setMaxLines(3);
        heading.setEllipsize(android.text.TextUtils.TruncateAt.END);
        a.grow(header,heading);
        a.gap(header,5);
        ImageButton close=new ImageButton(a);
        close.setImageResource(R.drawable.close);
        close.setColorFilter(a.MUTED);
        close.setContentDescription("Закрыть окно");
        background(close,a.TILE,22);
        close.setOnClickListener(v->cancel());
        header.addView(close,a.dp(40),a.dp(40));
        shell.addView(header);
        ScrollView viewport;
        if(content instanceof ScrollView) viewport=(ScrollView)content;
        else {
            viewport=new ScrollView(a);
            if(content!=null) viewport.addView(content);
            else if(spec.choices!=null) viewport.addView(options());
            else {
                TextView text=a.label(spec.message==null?"":spec.message,16,a.INK,false);
                text.setLineSpacing(a.dp(4),1);
                text.setPadding(a.dp(20),a.dp(4),a.dp(20),a.dp(12));
                viewport.addView(text);
            }
        }
        viewport.setOverScrollMode(View.OVER_SCROLL_IF_CONTENT_SCROLLS);
        viewport.setVerticalScrollBarEnabled(true);
        shell.addView(viewport,new LinearLayout.LayoutParams(-1,-2,1));
        if(!spec.labels.isEmpty()) {
            LinearLayout footer=a.box(false);
            footer.setPadding(a.dp(14),a.dp(12),a.dp(14),0);
            for(int id:new int[]{-2,-3,-1}) {
                String label=spec.labels.get(id);
                if(label==null) continue;
                if(footer.getChildCount()>0) a.gap(footer,7);
                boolean primary=id==-1, red=label.equals("Удалить");
                Button btn=new Button(a,null,android.R.attr.borderlessButtonStyle);
                btn.setAllCaps(false);
                btn.setText(label);
                btn.setTextSize(spec.labels.size()==3?14:15);
                btn.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
                btn.setTextColor(primary?Color.WHITE:red?a.RED:id==-3?accent:a.INK);
                btn.setGravity(Gravity.CENTER);
                btn.setStateListAnimator(null);
                btn.setMinimumWidth(0);
                btn.setMinWidth(0);
                btn.setMinHeight(a.dp(48));
                int bg=primary?(red?0xffd6323c:(a.dark?0xff3b7ff0:a.BLUE)):red?a.ROSE:id==-3?a.TINT:a.TILE;
                background(btn,bg,15);
                a.pad(btn,4,8);
                btn.setId(primary?android.R.id.button1:id==-2?android.R.id.button2:android.R.id.button3);
                btn.setOnClickListener(v->{
                    dismiss();
                    DialogInterface.OnClickListener cb=spec.clicks.get(id);
                    if(cb!=null)cb.onClick(this,id);
                });
                actions.put(id,btn);
                float weight=primary?(spec.labels.size()==3?1.38f:1.55f):1f;
                footer.addView(btn,new LinearLayout.LayoutParams(0,-2,weight));
            }
            shell.addView(footer);
        }
        setContentView(shell);
        int width=Math.min(a.dp(520),a.getResources().getDisplayMetrics().widthPixels-a.dp(20));
        win.setLayout(width,WindowManager.LayoutParams.WRAP_CONTENT);
        WindowManager.LayoutParams params=win.getAttributes();
        params.y=a.dp(10);
        win.setAttributes(params);
    }
    private LinearLayout options(){
        LinearLayout body=a.box(true);
        a.pad(body,14,2);
        for(int i=0;i<spec.choices.length;i++) {
            final int index=i;
            boolean selected=i==spec.selected;
            LinearLayout row=a.box(false);
            background(row,selected?a.TINT:a.TILE,15);
            row.setMinimumHeight(a.dp(52));
            a.pad(row,14,10);
            if(spec.symbol==R.drawable.attendance) {
                View dot=new View(a);
                int[] colors={0xff17af77,0xffef5350,0xffeea12b,0xff3979ed,0xff8e82e0,0xff9aa3b2,0xff9aa3b2};
                a.paint(dot,colors[i%colors.length],6);
                row.addView(dot,a.dp(10),a.dp(10));a.gap(row,10);
            }
            TextView label=a.label(spec.choices[i],16,selected?accent:a.INK,true);
            a.grow(row,label);
            ImageView glyph=a.art(selected?R.drawable.tick:R.drawable.next);
            glyph.setColorFilter(selected?accent:a.MUTED);
            row.addView(glyph,a.dp(20),a.dp(20));
            row.setSelected(selected);
            row.setFocusable(true);
            row.setOnClickListener(v->{dismiss();spec.onChoice.onClick(this,index);});
            body.addView(row);
            a.gap(body,6);
        }
        return body;
    }
}
