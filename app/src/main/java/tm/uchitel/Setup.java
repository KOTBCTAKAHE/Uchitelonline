package tm.uchitel;

import android.text.*;
import android.view.*;
import android.view.inputmethod.*;
import android.widget.*;

/** Первый запуск: язык приложения и имя учителя. */
final class Setup {
    final Journal a;
    final boolean before=L.tm;
    FrameLayout overlay;
    String typed="";
    Setup(Journal owner) { a=owner; }
    boolean showing() { return overlay!=null; }

    void show(FrameLayout stage) {
        typed=a.db.getString("nameDraft","");
        overlay=new FrameLayout(a);
        overlay.setClickable(true);
        overlay.setBackgroundColor(a.PAPER);
        overlay.setElevation(a.dp(12));
        stage.addView(overlay,-1,-1);
        overlay.setAlpha(0f);
        overlay.animate().alpha(1).setDuration(260).start();
        draw();
    }
    void draw() {
        overlay.removeAllViews();
        LinearLayout page=a.box(true);
        page.addView(new Ornament(a,Journal.WOOL,Journal.CREAM,Journal.GOLD),-1,a.dp(30));
        ScrollView viewport=new ScrollView(a);
        viewport.setFillViewport(true);
        LinearLayout body=a.box(true);
        body.setGravity(Gravity.CENTER);
        a.pad(body,24,16);
        LinearLayout languages=a.box(false);
        a.paint(languages,a.TILE,16);
        a.pad(languages,4,4);
        String[] names={"Русский","Türkmençe"};
        for(int i=0;i<2;i++) {
            boolean tm=i==1, on=L.tm==tm;
            TextView b=a.button(names[i],on?a.PRIMARY:a.TILE,on?a.WHITE:a.MUTED,()->{
                if(L.tm==tm) return;
                L.tm=tm;
                a.db.edit().putString("ui",tm?"tk":"ru").apply();
                draw();
            });
            b.setSelected(on);
            a.grow(languages,b);
        }
        body.addView(languages,-1,-2);
        a.gap(body,18);
        body.addView(a.art(R.drawable.school),-1,a.dp(150));
        a.gap(body,18);
        TextView head=a.title("Как вас зовут?",28);
        head.setGravity(Gravity.CENTER);
        body.addView(head,-1,-2);
        a.gap(body,6);
        TextView hint=a.label("Имя появится в приветствии на главном экране.",15,a.MUTED,false);
        hint.setGravity(Gravity.CENTER);
        body.addView(hint,-1,-2);
        a.gap(body,18);
        EditText name=a.field("Имя и отчество",typed,InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        name.setTextSize(19);
        name.setGravity(Gravity.CENTER);
        name.setFilters(new InputFilter[]{new InputFilter.LengthFilter(40)});
        name.setImeOptions(EditorInfo.IME_ACTION_DONE);
        body.addView(name,-1,a.dp(58));
        a.gap(body,12);
        TextView start=a.button("Начать",a.PRIMARY,a.WHITE,()->{
            String value=name.getText().toString().trim().replaceAll("\\s+"," ");
            if(value.length()<2) {name.setError(L.t("Введите имя"));name.requestFocus();return;}
            finish(value);
        });
        start.setTextSize(18);
        body.addView(start,-1,a.dp(58));
        a.gap(body,4);
        body.addView(a.button("Пропустить",android.graphics.Color.TRANSPARENT,a.MUTED,()->finish("")),-1,-2);
        name.setOnEditorActionListener((v,action,event)->{
            // Физическая клавиатура присылает Enter без действия IME.
            boolean enter=action==EditorInfo.IME_NULL&&event!=null&&event.getAction()==KeyEvent.ACTION_DOWN;
            if(action!=EditorInfo.IME_ACTION_DONE&&!enter) return false;
            start.performClick();
            return true;
        });
        name.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s,int x,int y,int z) {}
            public void onTextChanged(CharSequence s,int x,int y,int z) {}
            public void afterTextChanged(Editable s) {typed=s.toString();a.db.edit().putString("nameDraft",typed).apply();}
        });
        viewport.addView(body);
        page.addView(viewport,new LinearLayout.LayoutParams(-1,0,1));
        overlay.addView(page,-1,-1);
    }
    void finish(String name) {
        // Двойное нажатие: экран уже закрывается.
        if(overlay==null) return;
        a.db.edit().putString("teacher",name).putString("ui",L.tm?"tk":"ru").remove("nameDraft").apply();
        a.getSystemService(InputMethodManager.class).hideSoftInputFromWindow(overlay.getWindowToken(),0);
        if(L.tm!=before) {a.recreate();return;}
        FrameLayout gone=overlay;
        overlay=null;
        a.greet();
        gone.animate().alpha(0).setDuration(220).withEndAction(()->{
            ViewGroup parent=(ViewGroup)gone.getParent();
            if(parent!=null) parent.removeView(gone);
        }).start();
        a.begin();
    }
}
