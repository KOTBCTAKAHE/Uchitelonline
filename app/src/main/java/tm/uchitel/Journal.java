package tm.uchitel;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.telephony.SmsManager;
import android.telephony.SubscriptionManager;
import android.text.*;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.text.Collator;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class Journal extends Activity {
    int PAPER=0xffffffff, INK=0xff151619, GREEN=0xff08775b, MINT=0xffe1f6ed,
        MUTED=0xff70747e, WHITE=Color.WHITE, RED=0xffbc372e, ROSE=0xffffe7e5, TILE=0xfff6f7f8;
    final Locale ru = new Locale("ru");
    final ArrayList<Pupil> pupils = new ArrayList<>();

    SharedPreferences db;
    LocalDate day = LocalDate.now();
    String group = "", query = "";
    boolean onlyAbsent;
    LinearLayout list;
    TextView date, lessonButton, absentFilter, send;
    HorizontalScrollView tabStrip;
    LinearLayout tabs;
    EditText search;
    int shift=1, lesson=1;
    boolean automatic=true;
    TextView schedule;
    Panel sheet;
    final Runnable tick=new Runnable() {
        @Override public void run() {
            if(syncLesson()) render();
            updateSchedule();
            schedule.postDelayed(this,60000-System.currentTimeMillis()%60000+50);
        }
    };
    boolean syncLesson() {
        if(page!=0) return false;
        if(!day.equals(LocalDate.now())) automatic=true;
        if(!automatic) return false;
        java.time.LocalDateTime now=java.time.LocalDateTime.now();
        int minute=Schedule.minute(now.toLocalTime());
        int next=Schedule.selected(minute), nextShift=Schedule.shift(minute);
        if(day.equals(now.toLocalDate()) && lesson==next && shift==nextShift) return false;
        boolean editing=sheet!=null&&sheet.isShowing();
        boolean reviewing=preview!=null&&preview.isShowing();
        if(editing) sheet.dismiss();
        if(reviewing) preview.dismiss();
        if(editing||reviewing) toast("Урок сменился. Проверьте отметки ещё раз.");
        before.clear();
        lesson=next;
        shift=nextShift;
        day=now.toLocalDate();
        applyPlan();
        return true;
    }
    void updateSchedule() {
        if(page==0&&!Daily.schoolDay(LocalDate.now())) {
            schedule.setText("Сегодня выходной");
            lessonButton.setVisibility(View.GONE);
            return;
        }
        lessonButton.setVisibility(View.VISIBLE);
        String live=Schedule.status(Schedule.minute(java.time.LocalTime.now()));
        schedule.setText(page==0&&automatic?live:shift+"-я смена · "+Schedule.range(shift,lesson)+" · Вручную");
        lessonButton.setText("Урок "+lesson+" ▾");
    }
    ScrollView scroll;
    Panel preview;
    final SharedPreferences.OnSharedPreferenceChangeListener listener = (prefs,key) -> {
        if (key!=null && key.startsWith("sms/")) render();
    };

    int dp(int value) { return Math.round(value * getResources().getDisplayMetrics().density); }
    void pad(View v,int x,int y) { v.setPadding(dp(x),dp(y),dp(x),dp(y)); }
    void paint(View v,int color,int radius) {
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(color);
        bg.setCornerRadius(dp(radius));
        v.setBackground(bg);
    }
    LinearLayout box(boolean vertical) {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(vertical ? LinearLayout.VERTICAL : LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }
    void grow(LinearLayout parent,View child) {
        parent.addView(child,new LinearLayout.LayoutParams(0,-2,1));
    }
    void gap(LinearLayout parent,int n) { parent.addView(new Space(this),dp(n),dp(n)); }
    TextView label(String value,int size,int color,boolean bold) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        return t;
    }
    TextView button(String title,int bg,int fg,Runnable action) {
        TextView b = label(title,15,fg,true);
        b.setGravity(Gravity.CENTER);
        b.setMinHeight(dp(48));
        b.setMinWidth(dp(48));
        paint(b,bg,15);
        pad(b,12,8);
        b.setOnClickListener(v -> action.run());
        b.setFocusable(true);
        b.setForeground(getDrawable(android.R.drawable.list_selector_background));
        return b;
    }
    EditText field(String hint,String value,int type) {
        EditText e = new EditText(this);
        e.setSingleLine();
        e.setInputType(type);
        e.setHint(hint);
        e.setText(value);
        e.setTextColor(INK);
        e.setHintTextColor(MUTED);
        e.setTextSize(16);
        e.setMinHeight(dp(48));
        e.setOnFocusChangeListener((v,focused)->{
            GradientDrawable shape=new GradientDrawable();
            shape.setCornerRadius(dp(14));
            shape.setColor(focused?TINT:TILE);
            if(focused) shape.setStroke(dp(1),BLUE);
            v.setBackground(shape);
        });
        paint(e,TILE,14);
        pad(e,12,9);
        return e;
    }
    void toast(String message) { Toast.makeText(this,message,Toast.LENGTH_LONG).show(); }

    @Override public void onCreate(Bundle state) {
        db=getSharedPreferences("journal",0);
        dark=db.getBoolean("dark",false);
        if(dark) {
            setTheme(android.R.style.Theme_Material_NoActionBar);
            PAPER=0xff11151d; TILE=0xff202733; INK=0xfff3f6ff; MUTED=0xffb5c1d3;
            TINT=0xff203752; BLUE=0xff539afa; MINT=0xff153e36; GREEN=0xff7ee8be; ROSE=0xff4d242c; RED=0xffffa6a6;
        }
        turkmen=db.getBoolean("tm",false);
        super.onCreate(state);
        getWindow().setStatusBarColor(PAPER);
        getWindow().setNavigationBarColor(PAPER);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR |
            View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);

        if(dark)getWindow().getDecorView().setSystemUiVisibility(0);
        group = db.getString("group","");
        if(state!=null) {
            day=LocalDate.parse(state.getString("day",day.toString()));
            onlyAbsent=state.getBoolean("absent");
            shift=state.getInt("shift",1);
            lesson=state.getInt("lesson",1);
            automatic=state.getBoolean("auto",true);
        }
        try {
            JSONArray data = new JSONArray(db.getString("pupils","[]"));
            for(int i=0;i<data.length();i++) {
                JSONArray p=data.getJSONArray(i);
                pupils.add(new Pupil(p.getString(0),p.getString(1),p.getString(2),p.getString(3),p.optString(4,"")));
            }
        } catch(JSONException error) {
            toast("Не удалось прочитать журнал");
            finish();
            return;
        }
        if(state!=null) page=state.getInt("page",0);
        FrameLayout stage=new FrameLayout(this);
        LinearLayout root=box(true);
        root.setBackgroundColor(PAPER);
        pad(root,11,5);
        stage.addView(root);
        LinearLayout header=box(false);
        heading=label("",28,INK,true);
        heading.setTypeface(Typeface.DEFAULT_BOLD);
        heading.setLetterSpacing(-0.035f);
        grow(header,heading);
        add=button("＋ Ученик",TINT,BLUE,()->form(null));
        date=button("Дата",TINT,BLUE,this::pickDay);
        pad(date,8,4);
        date.setTextSize(14);
        date.setCompoundDrawablesWithIntrinsicBounds(R.drawable.calendar,0,0,0);
        date.setCompoundDrawablePadding(dp(5));
        header.addView(date);
        gap(header,6);
        pad(add,8,4);
        add.setTextSize(14);
        header.addView(add);
        root.addView(header);
        gap(root,6);
        scroll=new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout content=box(true);
        scroll.addView(content);
        root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        hero=new FrameLayout(this);
        paint(hero,TINT,15);
        hero.setClipToOutline(true);
        ImageView banner=art(R.drawable.campus);
        banner.setScaleType(ImageView.ScaleType.CENTER_CROP);
        hero.addView(banner,-1,-1);
        LinearLayout timeBox=box(true);
        pad(timeBox,16,6);
        TextClock clock=new TextClock(this);
        clock.setFormat12Hour("HH:mm");
        clock.setFormat24Hour("HH:mm");
        clock.setTextSize(27);
        clock.setTypeface(Typeface.DEFAULT_BOLD);
        clock.setLetterSpacing(-0.04f);
        clock.setTextColor(0xff14233e);
        timeBox.addView(clock);

        hero.addView(timeBox,-1,-1);

        week=new HorizontalScrollView(this);
        week.setHorizontalScrollBarEnabled(false);
        days=box(false);
        week.addView(days);
        content.addView(week);
        historyMode=button("",TINT,BLUE,()->{
            byLesson=!byLesson;
            onlyAbsent=false;
            search.setText("");
            reset();
        });
        content.addView(historyMode);
        tabStrip=new HorizontalScrollView(this);
        tabStrip.setHorizontalScrollBarEnabled(false);
        tabs=box(false);
        tabStrip.addView(tabs);
        stats=box(false);
        paint(stats,TILE,15);
        pad(stats,0,2);
        totalCount=counter("Всего",TILE,INK);
        divider(stats);
        here=counter("В классе",TILE,INK);
        divider(stats);
        awayCount=counter("Нет",TILE,INK);
        content.addView(stats);
        filters=box(true);
        gap(filters,10);
        LinearLayout line=box(false);
        paint(line,TINT,15);
        pad(line,10,9);
        ring=new Ring();
        line.addView(ring,dp(52),dp(52));
        gap(line,8);
        schedule=label("",14,BLUE,true);
        grow(line,schedule);
        gap(line,4);
        lessonButton=button("",BLUE,WHITE,this::pickLesson);
        pad(lessonButton,10,4);
        line.addView(lessonButton);
        line.setOnClickListener(v->pickLesson());
        filters.addView(line);
        gap(filters,10);
        content.addView(filters);
        content.addView(hero,-1,dp(Math.max(86,Math.min(140,(getResources().getConfiguration().screenWidthDp-22)/4))));
        content.addView(tabStrip);
        LinearLayout tools=box(false);
        search=field("Поиск по имени","",InputType.TYPE_CLASS_TEXT);
        paint(search,TILE,11);
        grow(tools,search);
        gap(tools,8);
        absentFilter=button("Нет",WHITE,INK,()->{onlyAbsent=!onlyAbsent;render();});
        tools.addView(absentFilter);
        gap(tools,6);
        sortButton=button("Сортировка",TINT,BLUE,this::chooseSort);
        sortButton.setTextSize(13);
        pad(sortButton,7,5);
        tools.addView(sortButton);
        roster=box(true);
        gap(roster,8);
        shortcuts=box(false);
        grow(shortcuts,button("Все присутствуют",MINT,GREEN,this::allPresent));
        gap(shortcuts,6);
        undo=button("Отменить",TINT,BLUE,this::undoChange);
        shortcuts.addView(undo);
        roster.addView(shortcuts);
        gap(roster,6);
        roster.addView(tools);
        gap(roster,10);
        list=box(true);
        roster.addView(list);
        content.addView(roster);
        settings=box(true);
        content.addView(settings);
        send=button("",BLUE,WHITE,this::review);
        root.addView(send,-1,dp(50));
        gap(root,7);
        LinearLayout nav=box(false);
        paint(nav,PAPER,26);
        nav.setElevation(dp(1));
        pad(nav,4,4);
        int[] icons={R.drawable.journal,R.drawable.people,R.drawable.history,R.drawable.chart,R.drawable.gear};
        for(int i=0;i<items.length;i++) {
            final int index=i;
            LinearLayout item=box(true);
            item.setGravity(Gravity.CENTER);
            pad(item,0,5);
            ImageView icon=art(icons[i]);
            pad(icon,7,7);
            item.addView(icon,dp(36),dp(36));
            gap(item,4);
            TextView title=label(names[i],11,MUTED,true);
            item.addView(title,-2,-2);
            item.setOnClickListener(v->navigate(index));
            item.setFocusable(true);
            grow(nav,item);
            items[i]=item;
            navIcons[i]=icon;
            navLabels[i]=title;
        }
        root.addView(nav);
        setContentView(stage);
        sortPupils();
        rebuildTabs();
        updates=new Updates(this);
        navigate(page);
        updates.check(false);
        if(state==null) welcome(stage);
        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s,int a,int b,int c) {}
            public void onTextChanged(CharSequence s,int a,int b,int c) {}
            public void afterTextChanged(Editable s) { query=s.toString().trim().toLowerCase(ru);reset(); }
        });
    }
    @Override protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putString("day",day.toString());
        out.putBoolean("absent",onlyAbsent);
        out.putInt("shift",shift);
        out.putInt("lesson",lesson);
        out.putBoolean("auto",automatic);
        out.putInt("page",page);
    }
    @Override protected void onResume() {
        super.onResume();
        if(list!=null) {
            db.registerOnSharedPreferenceChangeListener(listener);
            schedule.removeCallbacks(tick);
            tick.run();
            render();
        }
    }
    @Override protected void onPause() {
        if(db!=null) db.unregisterOnSharedPreferenceChangeListener(listener);
        if(schedule!=null) schedule.removeCallbacks(tick);
        super.onPause();
    }
    int BLUE=0xff3979ed,TINT=0xffeff4ff;
    final String[] names={"Журнал","Классы","История","Аналитика","Настройки"};
    final LinearLayout[] items=new LinearLayout[names.length];
    final ImageView[] navIcons=new ImageView[names.length];
    final TextView[] navLabels=new TextView[names.length];
    int page;
    TextView heading,add,here,awayCount,simChoice,totalCount;
    HorizontalScrollView week;
    LinearLayout days;
    Updates updates;
    LocalDate paintedDay,paintedToday;
    LinearLayout stats,filters,roster,settings;
    FrameLayout hero;
    Ring ring;

    void welcome(FrameLayout stage) {
        LinearLayout cover=box(true);
        cover.setGravity(Gravity.CENTER);
        cover.setClickable(true);
        cover.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
            dark?new int[]{PAPER,TILE,PAPER}:new int[]{0xffd9ecff,0xfffcfcff,0xffdeeaff}));
        FrameLayout scene=new FrameLayout(this);
        paint(scene,WHITE,26);
        scene.setClipToOutline(true);
        ImageView art=art(R.drawable.campus);
        art.setScaleType(ImageView.ScaleType.CENTER_CROP);
        scene.addView(art,-1,-1);
        int width=Math.min(440,getResources().getConfiguration().screenWidthDp-48);
        cover.addView(scene,dp(width),dp(width/3));
        gap(cover,22);
        TextView hello=label("Здравствуйте,",23,BLUE,true);
        TextView who=label("Сельби Сапаровна!",28,INK,true);
        who.setGravity(Gravity.CENTER);
        who.setLetterSpacing(-0.035f);
        who.setTypeface(Typeface.DEFAULT_BOLD);
        cover.addView(hello,-2,-2);
        cover.addView(who,-2,-2);
        stage.addView(cover,-1,-1);
        if(android.animation.ValueAnimator.areAnimatorsEnabled()) {
            art.setScaleX(1.16f);
            art.setScaleY(1.16f);
            art.animate().scaleX(1).scaleY(1).setDuration(1650).start();
            reveal(hello,130);
            reveal(who,320);
        }
        Runnable dismiss=()->cover.animate().alpha(0).translationY(-dp(12)).setDuration(280)
            .withEndAction(()->stage.removeView(cover)).start();
        cover.setOnClickListener(v->{cover.removeCallbacks(dismiss);dismiss.run();});
        cover.postDelayed(dismiss,1700);
    }
    void reveal(View view,int delay) {
        view.setTranslationY(dp(14));
        view.setAlpha(0f);
        view.animate().alpha(1).translationY(0).setStartDelay(delay).setDuration(330)
            .setInterpolator(new android.view.animation.DecelerateInterpolator()).start();
    }
    TextView counter(String caption,int bg,int color) {
        LinearLayout card=box(true);
        card.setGravity(Gravity.CENTER);
        paint(card,bg,20);
        pad(card,3,7);
        TextView number=label("0",19,color,true);
        number.setTypeface(Typeface.DEFAULT_BOLD);
        card.addView(number,-2,-2);
        card.addView(label(caption,13,color,true),-2,-2);
        grow(stats,card);
        return number;
    }
    class Ring extends View {
        final Paint brush=new Paint(Paint.ANTI_ALIAS_FLAG);
        float fraction;
        int target=-2;
        android.animation.ValueAnimator animator;
        Ring() { super(Journal.this); }
        void update(int present,int total) {
            int value=total==0?-1:Math.round(100f*present/total);
            if(value==target) return;
            target=value;
            setContentDescription(value<0?"Нет учеников":"Посещаемость "+value+"%");
            if(animator!=null) animator.cancel();
            animator=android.animation.ValueAnimator.ofFloat(fraction,Math.max(value,0)/100f);
            animator.setDuration(410);
            animator.addUpdateListener(a->{fraction=(float)a.getAnimatedValue();invalidate();});
            animator.start();
        }
        @Override protected void onDraw(Canvas c) {
            float s=getWidth()/2f,r=s-dp(6);
            brush.setStyle(Paint.Style.STROKE);
            brush.setStrokeWidth(dp(5));
            brush.setColor(target<0?0xffdce2ed:0xffff897e);
            c.drawCircle(s,s,r,brush);
            brush.setColor(0xff00ac80);
            c.drawArc(s-r,s-r,s+r,s+r,-90,360*fraction,false,brush);
            brush.setStyle(Paint.Style.FILL);
            brush.setColor(INK);
            brush.setTypeface(Typeface.DEFAULT_BOLD);
            brush.setTextSize(dp(12));
            brush.setTextAlign(Paint.Align.CENTER);
            c.drawText(target<0?"—":Math.round(fraction*100)+"%",s,s-(brush.ascent()+brush.descent())/2,brush);
        }
    }
    void navigate(int next) {
        if(next==0 && page!=0) automatic=true;
        before.clear();
        if(next==2) {
            if(page!=2) day=LocalDate.now();
            day=Daily.latest(day);
            byLesson=false;
        }
        page=next;
        for(int i=0;i<items.length;i++) {
            LinearLayout item=items[i];
            paint(navIcons[i],i==page?BLUE:TILE,10);
            item.setSelected(i==page);
            navIcons[i].setColorFilter(i==page?WHITE:0xff8a91a1);
            navLabels[i].setTextColor(i==page?BLUE:MUTED);
        }
        heading.setText(names[page]);
        date.setVisibility(page==2?View.VISIBLE:View.GONE);
        week.setVisibility(date.getVisibility());
        historyMode.setVisibility(date.getVisibility());
        add.setVisibility(page<2?View.VISIBLE:View.GONE);
        hero.setVisibility(page==0?View.VISIBLE:View.GONE);
        stats.setVisibility(page==0||page==2?View.VISIBLE:View.GONE);
        filters.setVisibility(stats.getVisibility());
        roster.setVisibility(page>=3?View.GONE:View.VISIBLE);
        settings.setVisibility(page>=3?View.VISIBLE:View.GONE);
        send.setVisibility(page==0?View.VISIBLE:View.GONE);
        absentFilter.setVisibility(page==1?View.GONE:View.VISIBLE);
        onlyAbsent=false;
        syncLesson();
        applyPlan();
        search.setText("");
        if(page==3) analytics();
        if(page==4) preferences();
        reset();
        reveal(scroll,0);
    }
    String message(Pupil p) {
        int type=reason(p);
        return p.fill(db.getString(templateKey(type==0),defaultText(type==0)),day,type,shift);
    }
    String templateKey(boolean school) {
        return (turkmen?"tm/":"")+(school?"schoolText":"lessonText");
    }
    String defaultText(boolean school) {
        if(!turkmen) return Pupil.template(school?0:1);
        return "{дата} • {смена}-nji çalşyk • {имя} ({класс}) — "+
            (school?"şu gün mekdebe gelmedi.":"№ {урок} sapaga gatnaşmady.");
    }
    void smsSettings() {
        settings.removeAllViews();
        gap(settings,14);
        settings.addView(button("‹  Настройки",TINT,BLUE,this::preferences));
        gap(settings,12);
        settings.addView(label("Язык рассылки",18,INK,true));
        LinearLayout languages=box(false);
        for(int i=0;i<2;i++) {
            boolean tm=i==1;
            grow(languages,button(tm?"Türkmençe":"Русский",turkmen==tm?BLUE:TILE,turkmen==tm?WHITE:INK,()->{
                turkmen=tm;db.edit().putBoolean("tm",tm).apply();smsSettings();
            }));
        }
        settings.addView(languages);
        gap(settings,12);
        settings.addView(label("Карта для отправки",18,INK,true));
        gap(settings,8);
        settings.addView(button(simLabel()+"  ▾",TILE,BLUE,this::chooseSim));
        gap(settings,20);
        settings.addView(label("Шаблоны сообщений",18,INK,true));
        TextView hint=label("Вставьте {имя}, {класс}, {дата}, {смена} или {урок}. Они заменятся данными ученика. Номер урока нужен только для пропуска занятия.",15,MUTED,false);
        pad(hint,0,10);
        settings.addView(hint);
        editor(true);
        editor(false);
        TextView note=label("Статус SMS виден в журнале и истории рядом с учеником. При ошибке проверьте причину перед повторной отправкой.",14,MUTED,false);
        pad(note,0,12);
        settings.addView(note);
    }
    void editor(boolean school) {
        String key=templateKey(school), original=defaultText(school);
        LinearLayout card=box(true);
        paint(card,TILE,16);
        pad(card,14,14);
        card.addView(label(school?"Нет в школе":"Нет на уроке",17,INK,true));
        gap(card,10);
        EditText text=field("Текст сообщения",db.getString(key,original),InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        text.setSingleLine(false);
        text.setMinLines(3);
        text.setGravity(Gravity.TOP);
        text.setFilters(new InputFilter[]{new InputFilter.LengthFilter(420)});
        card.addView(text);
        gap(card,8);
        LinearLayout actions=box(false);
        grow(actions,button("Сбросить",PAPER,BLUE,()->text.setText(original)));
        gap(actions,8);
        grow(actions,button("Сохранить",BLUE,WHITE,()->{
            String value=text.getText().toString().trim();
            if(!Pupil.validTemplate(value,school)) {
                text.setError(school?"Укажите {имя}. Уберите {урок} и неизвестные поля.":"Укажите {имя} и {урок}. Уберите неизвестные поля.");
                return;
            }
            db.edit().putString(key,value).apply();
            toast("Шаблон сохранён");
        }));
        card.addView(actions);
        settings.addView(card);
        gap(settings,12);
    }
    int selectedSim() {
        int id=db.getInt("sim",-1);
        return id<0?SubscriptionManager.getDefaultSmsSubscriptionId():id;
    }
    List<android.telephony.SubscriptionInfo> sims() {
        try {
            SubscriptionManager sm=getSystemService(SubscriptionManager.class);
            if(sm!=null) {
                List<android.telephony.SubscriptionInfo> cards=sm.getActiveSubscriptionInfoList();
                if(cards!=null) return cards;
            }
        } catch(SecurityException|UnsupportedOperationException ignored) {}
        return Collections.emptyList();
    }
    String simName(android.telephony.SubscriptionInfo info) {
        return "SIM "+(info.getSimSlotIndex()+1)+" · "+info.getDisplayName();
    }
    String simLabel() {
        if(db.getInt("sim",-1)<0) return "SIM по умолчанию";
        for(android.telephony.SubscriptionInfo info:sims())
            if(info.getSubscriptionId()==selectedSim()) return simName(info);
        return "SIM недоступна";
    }
    void chooseSim() {
        if(checkSelfPermission(Manifest.permission.READ_PHONE_STATE)!=PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.READ_PHONE_STATE},43);
            return;
        }
        showCards();
    }
    void showCards() {
        List<android.telephony.SubscriptionInfo> cards=sims();
        String[] names=new String[cards.size()+1];
        names[0]="SIM по умолчанию";
        for(int i=0;i<cards.size();i++) names[i+1]=simName(cards.get(i));
        new Panel.Builder(this).icon(R.drawable.mail).setTitle("Отправлять с карты")
            .setItems(names,(d,i)->{
                db.edit().putInt("sim",i==0?-1:cards.get(i-1).getSubscriptionId()).apply();
                if(page==4) smsSettings();
                if(preview!=null&&preview.isShowing()) simChoice.setText(simLabel()+"  ▾");
            }).show();
    }
    void reset() { scroll.scrollTo(0,0);render(); }
    void divider(LinearLayout parent) {
        View line=new View(this);
        line.setBackgroundColor(0xffe1e3e7);
        parent.addView(line,dp(1),dp(30));
    }
    void drawWeek(LocalDate today) {
        if(day.equals(paintedDay)&&today.equals(paintedToday)) return;
        paintedDay=day;
        paintedToday=today;
        days.removeAllViews();
        days.setPadding(0,dp(8),0,dp(12));
        LocalDate first=day.minusDays(day.getDayOfWeek().getValue()-1);
        String[] shortNames={"Пон","Вто","Сре","Чет","Пят","Суб"};
        int width=Math.max(dp(48),(getResources().getDisplayMetrics().widthPixels-dp(52))/6);
        for(int i=0;i<6;i++) {
            LocalDate value=first.plusDays(i);
            boolean selected=value.equals(day);
            LinearLayout cell=box(true);
            cell.setGravity(Gravity.CENTER);
            paint(cell,selected?BLUE:TILE,9);
            TextView number=label(String.valueOf(value.getDayOfMonth()),19,selected?WHITE:INK,true);
            number.setTypeface(Typeface.DEFAULT_BOLD);
            cell.addView(number,-2,-2);
            gap(cell,2);
            cell.addView(label(shortNames[i],15,selected?WHITE:INK,false),-2,-2);
            cell.setSelected(selected);
            cell.setFocusable(true);
            cell.setContentDescription(value.format(DateTimeFormatter.ofPattern("EEEE, d MMMM",ru)));
            cell.setEnabled(!value.isAfter(today));
            cell.setAlpha(cell.isEnabled()?1f:0.4f);
            cell.setOnClickListener(v->selectDay(value));
            days.addView(cell,width,dp(64));
            if(i<5) gap(days,6);
            if(selected) week.post(()->week.scrollTo(Math.max(0,cell.getRight()-week.getWidth()),0));
        }
    }
    @Override protected void onActivityResult(int request,int result,Intent data) {
        super.onActivityResult(request,result,data);
        if(result==RESULT_OK&&data!=null) {
            if(request==81)importContact(data.getData());
            if(request==82)saveReport(data.getData());
        }
        if(request==Updates.PERMISSION && updates!=null) updates.resumeInstall();
    }
    boolean byLesson=false;
    TextView historyMode,sortButton;
    boolean daily() {return page==2&&!byLesson;}
    void selectDay(LocalDate value) {
        if(!Daily.schoolDay(value)||value.isAfter(LocalDate.now())) return;
        day=value;
        byLesson=false;
        onlyAbsent=false;
        search.setText("");
        reset();
        reveal(list,0);
    }
    void pickDay() {
        LinearLayout panel=box(true);
        pad(panel,10,8);
        ScrollView viewport=new ScrollView(this);
        viewport.addView(panel);
        Panel dialog=new Panel.Builder(this).icon(R.drawable.calendar).setTitle("Выберите дату").setView(viewport)
            .setNegativeButton("Закрыть",null)
            .setPositiveButton("К последней дате",(d,i)->selectDay(Daily.latest(LocalDate.now()))).create();
        month(panel,dialog,day.withDayOfMonth(1));
        dialog.show();
    }
    void month(LinearLayout panel,Panel dialog,LocalDate first) {
        panel.removeAllViews();
        LinearLayout top=box(false);
        top.addView(button("‹",TINT,BLUE,()->month(panel,dialog,first.minusMonths(1))));
        TextView title=label(first.format(DateTimeFormatter.ofPattern("LLLL yyyy",ru)),17,INK,true);
        title.setGravity(Gravity.CENTER);
        grow(top,title);
        TextView next=button("›",TINT,BLUE,()->month(panel,dialog,first.plusMonths(1)));
        next.setEnabled(!first.plusMonths(1).isAfter(LocalDate.now()));
        next.setAlpha(next.isEnabled()?1f:0.3f);
        top.addView(next);
        panel.addView(top);
        LinearLayout labels=box(false);
        for(String name:new String[]{"Пн","Вт","Ср","Чт","Пт","Сб"}) {
            TextView t=label(name,14,MUTED,true);
            t.setGravity(Gravity.CENTER);
            pad(t,0,10);
            grow(labels,t);
        }
        panel.addView(labels);
        LocalDate start=first.minusDays(first.getDayOfWeek().getValue()-1);
        if(!Daily.schoolDay(first)) start=first.plusDays(1);
        for(;!start.isAfter(first.plusMonths(1).minusDays(1));start=start.plusWeeks(1)) {
            LinearLayout row=box(false);
            for(int i=0;i<6;i++) {
                LocalDate value=start.plusDays(i);
                boolean chosen=value.equals(day);
                TextView cell=button(value.getMonth()==first.getMonth()?""+value.getDayOfMonth():"",
                    chosen?BLUE:PAPER,chosen?WHITE:INK,()->{dialog.dismiss();selectDay(value);});
                pad(cell,0,0);
                cell.setEnabled(value.getMonth()==first.getMonth()&&!value.isAfter(LocalDate.now()));
                if(!cell.isEnabled()) cell.setAlpha(.28f);
                grow(row,cell);
            }
            panel.addView(row);
        }
    }
    void sortPupils() {
        pupils.sort(Daily.order(db.getBoolean("senior",true),db.getBoolean("reverseName",false)));
    }
    void chooseSort() {
        boolean[] flags={db.getBoolean("senior",true),db.getBoolean("reverseName",false)};
        LinearLayout body=box(true);
        pad(body,18,8);
        for(int i=0;i<2;i++) {
            int index=i;
            body.addView(label(i==0?"Порядок классов":"Фамилии внутри класса",15,MUTED,true));
            RadioGroup options=new RadioGroup(this);
            String[] labels=i==0?new String[]{"Сначала старшие","Сначала младшие"}:new String[]{"От Я до А","От А до Я"};
            for(int n=0;n<2;n++) {
                RadioButton b=new RadioButton(this);
                b.setId(View.generateViewId());
                b.setText(labels[n]);
                b.setMinHeight(dp(48));
                b.setTextColor(INK);
                b.setButtonTintList(android.content.res.ColorStateList.valueOf(BLUE));
                b.setPadding(dp(6),0,0,0);
                options.addView(b);
                if(flags[i]==(n==0)) options.check(b.getId());
            }
            options.setOnCheckedChangeListener((v,id)->flags[index]=id==v.getChildAt(0).getId());
            paint(options,TILE,15);
            pad(options,8,2);
            gap(body,7);
            body.addView(options);
            gap(body,12);
        }
        ScrollView viewport=new ScrollView(this);
        viewport.addView(body);
        new Panel.Builder(this).icon(R.drawable.gear).setTitle("Сортировка").setView(viewport)
            .setNegativeButton("Отмена",null).setPositiveButton("Применить",(d,i)->{
                db.edit().putBoolean("senior",flags[0]).putBoolean("reverseName",flags[1]).apply();
                sortPupils();
                rebuildTabs();
                reset();
                if(!daily()) tabStrip.post(()->tabStrip.scrollTo(0,0));
            }).show();
    }
    void renderDay() {
        int count=0;
        String previous="";
        TextView heading=label("",17,INK,true);
        pad(heading,4,10);
        list.addView(heading);
        for(Pupil p:pupils) {
            if(!p.name.toLowerCase(ru).contains(query)) continue;
            String detail=Daily.details(p,day,key->db.getBoolean("away/"+key,false));
            if(detail.isEmpty()) continue;
            if(!previous.equals(p.group)) {
                previous=p.group;
                TextView section=label(p.group+" класс",16,BLUE,true);
                pad(section,4,8);
                list.addView(section);
            }
            count++;
            LinearLayout row=box(true);
            paint(row,TILE,15);
            pad(row,14,12);
            row.addView(label(p.name,17,INK,true));
            gap(row,4);
            row.addView(label(detail,14,MUTED,false));
            list.addView(row);
            gap(list,6);
        }
        heading.setText((query.isEmpty()?"Отсутствовали":"Найдено")+" · "+count);
        if(count==0) list.addView(label(query.isEmpty()?"За этот день нет отметок об отсутствии":"Никого не нашли",16,MUTED,false));
    }
    ImageView art(int resource) {
        ImageView image=new ImageView(this);
        image.setImageResource(resource);
        image.setScaleType(ImageView.ScaleType.FIT_CENTER);
        image.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return image;
    }
    void rebuildTabs() {
        tabs.removeAllViews();
        Set<String> groups=new LinkedHashSet<>();
        for(Pupil p:pupils) groups.add(p.group);
        if(!groups.contains(group)) group=groups.isEmpty()?"":groups.iterator().next();
        db.edit().putString("group",group).apply();
        tabStrip.setVisibility(groups.isEmpty()?View.GONE:View.VISIBLE);
        tabs.setPadding(0,dp(10),0,dp(10));
        for(String g:groups) {
            boolean active=g.equals(group);
            TextView t=button(g,active?BLUE:TILE,active?WHITE:INK,()->{
                before.clear();
                group=g;
                onlyAbsent=false;
                search.setText("");
                rebuildTabs();
                reset();
                reveal(list,0);
            });
            t.setSelected(active);
            t.setMinHeight(dp(40));
            t.setMinWidth(dp(60));
            t.setTextSize(17);
            tabs.addView(t);
            gap(tabs,7);
            if(active) tabStrip.post(()->tabStrip.smoothScrollTo(t.getLeft()-(tabStrip.getWidth()-t.getWidth())/2,0));
        }
    }
    void pickLesson() {
        if(!Daily.schoolDay(day)) return;
        boolean live=page==0 && day.equals(LocalDate.now());
        int offset=live?1:0;
        String[] choices=new String[2*Schedule.COUNT+offset];
        if(live) choices[0]="Авто по времени";
        for(int s=1;s<=2;s++) for(int n=1;n<=Schedule.COUNT;n++)
            choices[(s-1)*Schedule.COUNT+n-1+offset]=s+"-я смена · "+n+" урок · "+Schedule.range(s,n);
        new Panel.Builder(this).icon(R.drawable.calendar).setTitle("Смена и урок")
            .setSingleChoiceItems(choices,live&&automatic?0:(shift-1)*Schedule.COUNT+lesson-1+offset,(d,i)->{
                automatic=live&&i==0;
                before.clear();
                if(automatic) {syncLesson();applyPlan();}
                else {
                    shift=1+(i-offset)/Schedule.COUNT;
                    lesson=1+(i-offset)%Schedule.COUNT;
                }
                d.dismiss();
                reset();
            }).show();
    }
    int reason(Pupil p) {
        if(db.getBoolean("away/"+p.event(day,shift,0),false)) return 0;
        return db.getBoolean("away/"+p.event(day,shift,lesson),false)?lesson:-1;
    }
    boolean dark, turkmen;
    java.time.YearMonth monthShown=java.time.YearMonth.now();
    String report;
    void applyPlan() {
        if(page!=0||!automatic||!Daily.schoolDay(day)) return;
        String planned=db.getString(Book.slot(day.getDayOfWeek().getValue(),shift,lesson),"");
        if(!planned.isEmpty()&&!planned.equals(group)&&pupils.stream().anyMatch(p->p.group.equals(planned))) {
            group=planned; onlyAbsent=false; search.setText(""); rebuildTabs();
            scroll.scrollTo(0,0);
        }
    }
    void timetable(int weekday,int half) {
        Set<String> choices=new LinkedHashSet<>();
        choices.add("Нет занятия");
        for(Pupil p:pupils) choices.add(p.group);
        String[] classes=choices.toArray(new String[0]);
        LinearLayout body=box(true);pad(body,16,6);
        String[] weekdays={"Понедельник","Вторник","Среда","Четверг","Пятница","Суббота"};
        Panel dialog=new Panel.Builder(this).icon(R.drawable.calendar).setTitle("Расписание").setPositiveButton("Готово",null).create();
        body.addView(button(weekdays[weekday-1]+"  ▾",TINT,BLUE,()->
            new Panel.Builder(this).icon(R.drawable.calendar).setTitle("День недели").setItems(weekdays,(d,i)->{dialog.dismiss();timetable(i+1,half);}).show()));
        LinearLayout shifts=box(false);
        for(int i=1;i<=2;i++){
            int s=i;
            grow(shifts,button(s+"-я смена",s==half?BLUE:TILE,s==half?Color.WHITE:INK,()->{
                dialog.dismiss();timetable(weekday,s);
            }));
        }
        gap(body,6);body.addView(shifts);
        for(int n=1;n<=6;n++) {
            String key=Book.slot(weekday,half,n);
            LinearLayout row=box(false);
            grow(row,label(n+"   "+Schedule.range(half,n),15,INK,true));
            TextView select=button(db.getString(key,"Нет занятия")+" ▾",TILE,BLUE,()->{});
            select.setOnClickListener(v->new Panel.Builder(this).icon(R.drawable.people).setTitle("Выберите класс")
                .setItems(classes,(d,i)->{
                    if(i==0) db.edit().remove(key).apply(); else db.edit().putString(key,classes[i]).apply();
                    select.setText(classes[i]+" ▾");
                }).show());
            row.addView(select);gap(body,6);body.addView(row);
        }
        gap(body,8);
        body.addView(label("Классы берутся из списка учеников. Выбор сохраняется сразу. В режиме «Авто» класс сменится с началом занятия.",14,MUTED,false));
        ScrollView viewport=new ScrollView(this);viewport.addView(body);dialog.setView(viewport);dialog.show();
    }
    void preferences() {
        settings.removeAllViews();
        gap(settings,10);
        settings.addView(button("Расписание классов",BLUE,Color.WHITE,()->timetable(Math.min(6,LocalDate.now().getDayOfWeek().getValue()),shift)));
        gap(settings,8);
        settings.addView(button("SMS · шаблоны и SIM",TINT,BLUE,this::smsSettings));
        Switch theme=new Switch(this);
        theme.setText("Тёмная тема");theme.setTextColor(INK);theme.setChecked(dark);pad(theme,8,15);
        theme.setOnCheckedChangeListener((v,on)->{db.edit().putBoolean("dark",on).apply();recreate();});
        settings.addView(theme);
        settings.addView(label("Перекличка",18,INK,true));
        TextView tip=label("Нажмите статус один раз — нет в школе, дважды — нет на уроке. Удерживайте статус для других действий. Нажмите на имя для статистики.",15,MUTED,false);
        pad(tip,0,10);settings.addView(tip);
        LinearLayout updateBox=box(true);
        updates.panel(updateBox);
        settings.addView(updateBox);
    }
    Book.Summary summary(Pupil p,java.time.YearMonth month) {
        return new Book.Summary(p,month,key->db.getBoolean(key,false));
    }
    void profile(Pupil p) {
        java.time.YearMonth m=page==3?monthShown:java.time.YearMonth.from(day);
        Book.Summary s=summary(p,m);
        String details=m.format(DateTimeFormatter.ofPattern("LLLL yyyy",ru))+"\n"+s.line()+"\n\n"+String.join("\n",s.details);
        new Panel.Builder(this).icon(R.drawable.chart).setTitle(p.name+" · "+p.group).setMessage(details)
            .setPositiveButton("Закрыть",null).setNeutralButton("Изменить",(d,i)->form(p)).show();
    }
    String reportGroup="";
    void analytics() {
        settings.removeAllViews();
        gap(settings,8);
        LinearLayout line=box(false);
        line.addView(button("‹",TINT,BLUE,()->{monthShown=monthShown.minusMonths(1);analytics();}));
        TextView title=label(monthShown.format(DateTimeFormatter.ofPattern("LLLL yyyy",ru)),17,INK,true);
        title.setGravity(Gravity.CENTER);grow(line,title);
        TextView next=button("›",TINT,BLUE,()->{monthShown=monthShown.plusMonths(1);analytics();});
        next.setEnabled(monthShown.isBefore(java.time.YearMonth.now()));next.setAlpha(next.isEnabled()?1f:.3f);line.addView(next);
        settings.addView(line);gap(settings,8);
        List<String> groups=new ArrayList<>();groups.add("Все классы");
        for(Pupil p:pupils)if(!groups.contains(p.group))groups.add(p.group);
        if(!groups.contains(reportGroup))reportGroup="";
        settings.addView(button((reportGroup.isEmpty()?"Все классы":reportGroup)+"  ▾",TILE,BLUE,()->
            new Panel.Builder(this).icon(R.drawable.people).setTitle("Класс для отчёта").setItems(groups.toArray(new String[0]),(d,i)->{
                reportGroup=i==0?"":groups.get(i);analytics();
            }).show()));
        gap(settings,8);
        ArrayList<Book.Summary> data=new ArrayList<>();
        for(Pupil p:pupils) if(reportGroup.isEmpty()||reportGroup.equals(p.group)) data.add(summary(p,monthShown));
        data.sort(Comparator.comparingInt((Book.Summary s)->s.days).thenComparingInt(s->s.lessons).reversed());
        StringBuilder csv=new StringBuilder("\ufeffМесяц;Класс;Ученик;Даты с пропусками;Полные дни;Отдельные уроки;Опоздания\r\n");
        TextView help=label("Сначала ученики с наибольшим числом дней с пропусками. Полный день и отдельные уроки считаются раздельно.",14,MUTED,false);
        settings.addView(help);gap(settings,8);
        if(!data.isEmpty()) settings.addView(button("Сохранить отчёт CSV",TINT,BLUE,()->{
            report=csv.toString();
            try {startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                .setType("text/csv").putExtra(Intent.EXTRA_TITLE,"Attendance-"+monthShown+".csv"),82);}
            catch(RuntimeException e){toast("Нет приложения для сохранения файла");}
        }));
        else settings.addView(label("Добавьте учеников в журнал",16,INK,true));
        for(Book.Summary s:data) {
            Pupil p=s.pupil;
            csv.append(monthShown+";"+p.group+";"+Book.csv(p.name)+";"+s.days+";"+s.full+";"+s.lessons+";"+s.late+"\r\n");
            LinearLayout row=box(true);pad(row,12,12);paint(row,TILE,16);
            row.addView(label(p.name+" · "+p.group,17,INK,true));
            gap(row,4);row.addView(label(s.line(),14,MUTED,false));
            ProgressBar bar=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);
            bar.setMax(Math.max(1,data.get(0).days));bar.setProgress(s.days);
            row.addView(bar,-1,dp(9));
            row.setOnClickListener(v->profile(p));gap(settings,8);settings.addView(row);
        }
    }
    void saveReport(Uri uri) {
        if(uri==null||report==null){toast("Повторите сохранение");return;}
        try(java.io.OutputStream out=getContentResolver().openOutputStream(uri,"wt")) {
            out.write(report.getBytes(java.nio.charset.StandardCharsets.UTF_8));toast("Отчёт сохранён");
        } catch(Exception e) {toast("Не удалось записать файл");}
        report=null;
    }
    final Map<String,Boolean> before=new LinkedHashMap<>();
    TextView undo;
    LinearLayout shortcuts;
    void change(SharedPreferences.Editor edit,String key,boolean value) {
        before.putIfAbsent(key,db.getBoolean(key,false));
        if(value) edit.putBoolean(key,true); else edit.remove(key);
    }
    void undoChange() {
        SharedPreferences.Editor edit=db.edit();
        before.forEach((key,value)->{if(value)edit.putBoolean(key,true);else edit.remove(key);});
        before.clear();
        edit.apply();
        render();
        toast("Отметки восстановлены");
    }
    boolean late(Pupil p) {return db.getBoolean("late/"+p.event(day,shift,lesson),false);}
    void changeMark(SharedPreferences.Editor edit,Pupil p,int mode,int from) {
        String full="away/"+p.event(day,shift,0);
        boolean whole=db.getBoolean(full,false);
        change(edit,full,mode==1);
        for(int n=1;n<=6;n++) {
            String id=p.event(day,shift,n);
            if(mode==1 || mode==4) {
                change(edit,"away/"+id, mode==4 && n<from);
                change(edit,"late/"+id,mode==4 && n==from);
            } else if(n==lesson) {
                change(edit,"away/"+id,mode==2);
                change(edit,"late/"+id,mode==3);
            } else if(whole) change(edit,"away/"+id,true);
        }
    }
    void mark(Pupil p,int mode,int from) {
        if(syncLesson()||!Daily.schoolDay(day)) {render();toast("Проверьте выбранный урок");return;}
        before.clear();
        SharedPreferences.Editor edit=db.edit();
        changeMark(edit,p,mode,from);
        edit.apply();
        list.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY);
        render();
    }
    void allPresent() {
        if(!Daily.schoolDay(day)||syncLesson()){render();return;}
        String scope=day+"/"+shift+"/"+lesson+"/"+group;
        new Panel.Builder(this).icon(R.drawable.tick).setTitle("Все присутствуют?")
          .setMessage(group+" · урок "+lesson+". Снять пропуски на этом уроке у всего класса? Отметки об опоздании сохранятся.")
          .setPositiveButton("Да",(d,i)->{
              if(syncLesson()||!scope.equals(day+"/"+shift+"/"+lesson+"/"+group)){render();return;}
              before.clear();
              SharedPreferences.Editor edit=db.edit();
              for(Pupil p:pupils) if(p.group.equals(group)&&absent(p)) changeMark(edit,p,0,0);
              edit.apply(); render();toast("Все присутствуют");
          }).setNegativeButton("Отмена",null).show();
    }
    void markAttendance(Pupil p) {
        String[] choices={"Здесь","Нет в школе • вся смена","Нет на уроке № "+lesson,"Опоздал на этот урок","Пришёл с урока…","Карточка ученика"};
        sheet=new Panel.Builder(this).icon(R.drawable.attendance).setTitle(p.name+" · "+group)
            .setItems(choices,(d,i)->{
                if(i==5){profile(p);return;}
                if(i==4) {
                    String[] starts=new String[6];
                    for(int n=1;n<=6;n++) starts[n-1]="С "+n+"-го урока";
                    sheet=new Panel.Builder(this).icon(R.drawable.calendar).setTitle("С какого урока пришёл?")
                        .setItems(starts,(dlg,n)->mark(p,4,n+1)).setNegativeButton("Отмена",null).show();
                } else mark(p,i,0);
            }).setNegativeButton("Отмена",null).show();
    }
    void gestures(View target,Pupil p) {
        final String scope=day+"/"+shift+"/"+lesson+"/"+group+"/"+page;
        target.setOnLongClickListener(v->{markAttendance(p);return true;});
        target.setOnClickListener(new View.OnClickListener(){
            Runnable single;
            public void onClick(View v) {
                if(single!=null) {
                    list.removeCallbacks(single); single=null;
                    mark(p,2,0);
                    return;
                }
                single=()->{
                    single=null;
                    if(scope.equals(day+"/"+shift+"/"+lesson+"/"+group+"/"+page)&&pupils.contains(p)
                        &&!isFinishing()&&!isDestroyed()&&hasWindowFocus()) mark(p,1,0);
                };
                list.postDelayed(single,ViewConfiguration.getDoubleTapTimeout());
            }
        });
    }
    void phoneLine(LinearLayout body,EditText field) {
        LinearLayout row=box(false);
        grow(row,field);
        gap(row,6);
        TextView pick=button("Контакты",TINT,BLUE,()->{
            contactField=field;
            Intent intent=new Intent(Intent.ACTION_PICK,android.provider.ContactsContract.CommonDataKinds.Phone.CONTENT_URI);
            try{startActivityForResult(intent,81);}
            catch(RuntimeException e){toast("Контакты недоступны. Введите номер вручную.");}
        });
        pad(pick,6,6);
        pick.setTextSize(13);
        row.addView(pick);body.addView(row);
    }
    EditText contactField;
    void importContact(Uri uri) {
        if(contactField==null||uri==null) return;
        try(android.database.Cursor c=getContentResolver().query(uri,
              new String[]{android.provider.ContactsContract.CommonDataKinds.Phone.NUMBER},null,null,null)) {
            if(c==null||!c.moveToFirst()||c.isNull(0)) throw new IllegalArgumentException();
            contactField.setText(Pupil.normalize(c.getString(0)));
        } catch(RuntimeException e) {toast("Не удалось получить номер. Введите вручную.");}
    }
    String recipientState(Pupil p,String number) {
        int type=reason(p);
        if(type<0)return "";
        String previous=number.equals(p.phone)?db.getString("sms/"+p.event(day,shift,type),""):"";
        return db.getString("sms/"+Book.dest(p,number,day,shift,type),previous);
    }
    String state(Pupil p) {
        String result="";
        for(String number:p.numbers()) {
            String status=recipientState(p,number);
            if(status.equals("failed")||status.equals("partial")) return status;
            if(status.equals("pending")) result=status;
            else if(result.isEmpty()) result=status;
        }
        return result;
    }
    String statusText(Pupil p) {
        List<String> info=new ArrayList<>();
        for(String number:p.numbers()) {
            String key=Book.dest(p,number,day,shift,reason(p));
            String s=switch(recipientState(p,number)) {
                case "sent" -> "Отправлено";
                case "failed" -> db.getString("error/"+key,"Ошибка SMS");
                case "partial" -> "Часть SMS не ушла";
                case "pending" -> "Ожидаем ответ";
                default -> "";
            };
            if(!s.isEmpty())info.add((p.second.isEmpty()?"":"…"+number.substring(Math.max(0,number.length()-4))+" ")+s);
        }
        return String.join("\n",info);
    }
    List<Book.Packet> packets(boolean retry,boolean all) {
        Map<String,Book.Packet> out=new LinkedHashMap<>();
        if(!day.equals(LocalDate.now())||!Daily.schoolDay(day)) return new ArrayList<>();
        for(Pupil p:pupils) {
            if((!all&&!group.equals(p.group))||!absent(p)) continue;
            for(String number:p.numbers()) Book.include(out,number,
                Book.dest(p,number,day,shift,reason(p)),message(p),recipientState(p,number),retry);
        }
        return new ArrayList<>(out.values());
    }
    void review() {review(false,false);}
    void review(boolean retry,boolean all) {
        if(syncLesson()) {render();toast("Урок сменился. Проверьте список.");return;}
        List<Book.Packet> batch=packets(retry,all);
        if(batch.isEmpty()){toast(retry?"Нет неудачных отправок":"Нет новых сообщений");return;}
        LinearLayout body=box(true);
        pad(body,18,8);
        simChoice=button(simLabel()+"  ▾",TINT,BLUE,this::chooseSim);
        body.addView(simChoice);
        gap(body,10);
        body.addView(label((all?"Все классы":"Класс "+group)+" · "+shift+"-я смена · урок "+lesson+
            ". Поиск не ограничивает список. На один номер отправляется одно общее сообщение.",15,MUTED,false));
        if(!retry&&packets(true,all).size()>0)
            body.addView(button("Только неудачные",ROSE,RED,()->{preview.dismiss();review(true,all);}));
        if(!retry && (all||packets(false,true).stream().mapToInt(b->b.lines.size()).sum()>
            batch.stream().mapToInt(b->b.lines.size()).sum()))
            body.addView(button(all?"Только "+group:"Включить другие классы",TINT,BLUE,()->{preview.dismiss();review(false,!all);}));
        ArrayList<CheckBox> chosen=new ArrayList<>();
        for(Book.Packet item:batch) {
            gap(body,10);
            CheckBox check=new CheckBox(this);
            check.setText(item.phone+(item.failed?" · повтор":""));
            check.setTextColor(item.failed?RED:INK);
            check.setButtonTintList(android.content.res.ColorStateList.valueOf(BLUE));
            check.setMinHeight(dp(44));
            check.setChecked(true);
            chosen.add(check); body.addView(check);
            TextView bubble=label(item.text(),16,INK,false);
            paint(bubble,TINT,18);pad(bubble,14,12);body.addView(bubble);
        }
        gap(body,10);
        body.addView(label("Проверьте номера и имена. Оператор может брать плату за каждую часть SMS.",14,RED,true));
        ScrollView viewport=new ScrollView(this);viewport.addView(body);
        preview=new Panel.Builder(this).icon(R.drawable.mail).setTitle(retry?"Повтор после ошибки":"Сообщения родителям")
            .setView(viewport).setNegativeButton("Отмена",null).setPositiveButton("Отправить",null).show();
        Button confirm=preview.getButton(-1);
        Runnable recount=()->{
            int count=0;
            for(CheckBox c:chosen) if(c.isChecked()) count++;
            confirm.setEnabled(count>0);
            confirm.setAlpha(count>0?1f:.45f);
            confirm.setText("Отправить ("+count+")");
        };
        for(CheckBox c:chosen)c.setOnCheckedChangeListener((v,on)->recount.run());
        recount.run();
        confirm.setOnClickListener(v->{
            if(syncLesson()||!day.equals(LocalDate.now())){preview.dismiss();render();return;}
            if(checkSelfPermission(Manifest.permission.SEND_SMS)!=PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{Manifest.permission.SEND_SMS},42);return;
            }
            int sim=selectedSim();
            if(sim<0||(db.getInt("sim",-1)>=0&&sims().stream().noneMatch(s->s.getSubscriptionId()==sim))) {
                toast("Выберите активную SIM для SMS");return;
            }
            confirm.setEnabled(false);preview.dismiss();
            SmsManager manager=SmsManager.getSmsManagerForSubscriptionId(sim);
            for(int i=0;i<batch.size();i++) if(chosen.get(i).isChecked()) dispatch(manager,batch.get(i));
            render();
        });
    }
    void dispatch(SmsManager manager,Book.Packet item) {
        String token=UUID.randomUUID().toString();
        ArrayList<String> keys=new ArrayList<>(item.lines.keySet());
        SharedPreferences.Editor edit=db.edit();
        for(String k:keys) {
            String state=db.getString("sms/"+k,"");
            if(!state.isEmpty()&&!state.equals("failed")) return;
            edit.putString("sms/"+k,"pending").putString("token/"+k,token)
                .putInt("count/"+k,0).putInt("ok/"+k,0);
        }
        if(!edit.commit()) {toast("Не удалось сохранить статус SMS");return;}
        try {
            ArrayList<String> parts=manager.divideMessage(item.text());
            ArrayList<PendingIntent> callbacks=new ArrayList<>();
            for(int i=0;i<parts.size();i++) {
                Intent result=new Intent(this,Receipt.class).setData(Uri.parse("uchitel://sms/"+token+"/"+i))
                    .putStringArrayListExtra("keys",keys).putExtra("total",parts.size()).putExtra("token",token);
                callbacks.add(PendingIntent.getBroadcast(this,0,result,PendingIntent.FLAG_ONE_SHOT|PendingIntent.FLAG_IMMUTABLE));
            }
            manager.sendMultipartTextMessage(item.phone,null,parts,callbacks,null);
        } catch(RuntimeException error) {
            SharedPreferences.Editor failure=db.edit();
            for(String k:keys)failure.putString("error/"+k,error instanceof SecurityException?"Нет разрешения":"Проверьте номер и SIM")
                .putString("sms/"+k,"failed");
            failure.apply();
        }
    }
    boolean absent(Pupil p) { return reason(p)>=0; }
    void render() {
        list.removeAllViews();

        int total=0, away=0;
        LocalDate today=LocalDate.now();
        boolean overview=daily();
        historyMode.setText(overview?"Все классы · открыть по урокам  ›":"‹  Все отсутствующие за день");
        tabStrip.setVisibility(page>=3||overview||pupils.isEmpty()?View.GONE:View.VISIBLE);
        stats.setVisibility(page==0||(page==2&&!overview)?View.VISIBLE:View.GONE);
        filters.setVisibility(stats.getVisibility());
        absentFilter.setVisibility(page==1||overview?View.GONE:View.VISIBLE);
        if(page==2) {
            date.setText(day.format(DateTimeFormatter.ofPattern("d MMM yyyy",ru)));
            drawWeek(today);
        }
        shortcuts.setVisibility(page==0&&!pupils.isEmpty()&&Daily.schoolDay(day)?View.VISIBLE:View.GONE);
        undo.setEnabled(!before.isEmpty());undo.setAlpha(before.isEmpty()?.45f:1f);
        if(overview) {renderDay();return;}
        if(page>=3)return;
        updateSchedule();
        paint(absentFilter,onlyAbsent?ROSE:TILE,15);
        absentFilter.setText(onlyAbsent?"✓ Нет":"Нет");
        absentFilter.setTextColor(onlyAbsent?RED:INK);
        for(Pupil p:pupils) {
            if(!p.group.equals(group)) continue;
            total++;
            boolean missing=absent(p);
            if(missing) away++;
            String status=state(p);

            if((onlyAbsent&&!missing)||!p.name.toLowerCase(ru).contains(query)) continue;
            LinearLayout row=box(false);
            paint(row,TILE,15);
            pad(row,10,9);
            TextView badge=button(p.name.substring(0,p.name.offsetByCodePoints(0,1)).toUpperCase(ru),
                total%2==0&&!dark?0xffefeaff:TINT,INK,()->form(p));
            paint(badge,total%2==0&&!dark?0xffefeaff:TINT,24);
            badge.setTextSize(19);
            badge.setContentDescription("Изменить данные: "+p.name);
            row.addView(badge);
            gap(row,10);
            LinearLayout middle=box(true);
            middle.addView(label(p.name,17,INK,true));
            String info=missing?statusText(p):"";
            if(info.isEmpty()) info="Статистика  ›";
            if(page==1) info=String.join("\n",p.numbers());
            middle.addView(label(info,13,page==1?MUTED:status.equals("failed")||status.equals("partial")?RED:MUTED,false));
            middle.setOnClickListener(v->profile(p));
            grow(row,middle);
            gap(row,6);
            boolean school=reason(p)==0;
            String title=late(p)?"Опоздал":!missing?"Здесь":school?"Нет в школе":"Нет на уроке";
            TextView mark=button(title,!missing?MINT:school?ROSE:0xffffedc5,
                !missing?GREEN:school?RED:0xff80500d,()->markAttendance(p));
            if(late(p)){paint(mark,TINT,14);mark.setTextColor(BLUE);}
            if(page==0) gestures(mark,p);
            mark.setEnabled(Daily.schoolDay(day));
            if(!Daily.schoolDay(day)) mark.setText("Выходной");
            mark.setTextSize(14);
            pad(mark,9,6);
            mark.setContentDescription(p.name+", "+title+". Изменить отметку");
            row.addView(page==1?button("Править",TINT,BLUE,()->form(p)):mark);
            list.addView(row);
            gap(list,8);
        }
        totalCount.setText(Integer.toString(total));
        ring.update(total-away,total);
        here.setText(Integer.toString(total-away));
        awayCount.setText(Integer.toString(away));
        if(list.getChildCount()==0) {
            ImageView books=art(R.drawable.books);
            list.addView(books,-1,dp(112));
            TextView empty=label(pupils.isEmpty()?"Добавьте первого ученика":query.isEmpty()&&onlyAbsent?"Все на месте":"Никого не нашли",20,INK,true);
            empty.setGravity(Gravity.CENTER);
            list.addView(empty);
            if(pupils.isEmpty()) {
                TextView tip=label("У каждого класса будет своя вкладка. Нажмите «Здесь», чтобы выбрать вид отсутствия.",16,MUTED,false);
                tip.setGravity(Gravity.CENTER);
                pad(tip,14,14);
                list.addView(tip);
            }
        }
        if(!Daily.schoolDay(day)) {send.setText("Сегодня выходной");send.setEnabled(false);send.setAlpha(.55f);return;}
        int recipients=packets(false,false).size();
        boolean active=recipients>0;
        send.setText(!day.equals(today)?"Архив • выбрать сегодня":active?"Проверить SMS  ·  "+recipients:away==0?"Отметьте отсутствующих":"Новых SMS нет");
        send.setEnabled(active||!day.equals(today));
        send.setAlpha(send.isEnabled()?1f:0.55f);
    }

    void save() {
        sortPupils();
        JSONArray data=new JSONArray();
        boolean found=false;
        for(Pupil p:pupils) {
            data.put(new JSONArray().put(p.id).put(p.name).put(p.group).put(p.phone).put(p.second));
            if(p.group.equals(group)) found=true;
        }
        if(!found) group="";
        rebuildTabs();
        db.edit().putString("pupils",data.toString()).putString("group",group).apply();
        render();
    }

    void form(Pupil old) {
        LinearLayout body=box(true);
        pad(body,18,4);
        String initial=old!=null?old.group:group.isEmpty()?db.getString("last",""):group;
        int split=Math.max(0,initial.length()-1);
        EditText name=field("Фамилия и имя",old==null?"":old.name,InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        EditText phone=field("+993 …",old==null?"+993":old.phone,InputType.TYPE_CLASS_PHONE);
        phone.setSelection(phone.length());
        EditText second=field("+993 …",old==null?"":old.second,InputType.TYPE_CLASS_PHONE);
        EditText grade=field("1–12",initial.substring(0,split),InputType.TYPE_CLASS_NUMBER);
        EditText letter=field("Б",initial.substring(split),InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS);

        body.addView(label("Ученик",14,MUTED,true));
        gap(body,6);body.addView(name);
        gap(body,12);
        body.addView(label("Класс и буква",14,MUTED,true));
        LinearLayout pair=box(false);
        grow(pair,grade);
        gap(pair,10);
        grow(pair,letter);
        gap(body,6);body.addView(pair);
        gap(body,12);
        body.addView(label("Телефон родителя",14,MUTED,true));
        gap(body,6);phoneLine(body,phone);
        gap(body,10);
        body.addView(label("Второй родитель · по желанию",14,MUTED,true));
        gap(body,6);phoneLine(body,second);
        ScrollView content=new ScrollView(this);
        content.addView(body);
        Panel dialog=new Panel.Builder(this).icon(R.drawable.people).setTitle(old==null?"Новый ученик":"Карточка ученика")
            .setView(content).setNegativeButton("Отмена",null).setPositiveButton("Сохранить",null)
            .setNeutralButton(old==null?"Ещё":"Удалить",null).create();
        dialog.show();
        View.OnClickListener submit=v->{
            String g=grade.getText().toString().trim(), b=letter.getText().toString().trim();
            Pupil p=new Pupil(old==null?UUID.randomUUID().toString():old.id,name.getText().toString(),g+b,phone.getText().toString(),second.getText().toString());
            if(p.name.length()<2||p.name.length()>60) { name.setError("От 2 до 60 символов");return; }
            if(!g.matches("[1-9]|1[0-2]")) {grade.setError("От 1 до 12");return;}
            if(!b.matches("[А-Яа-яЁёa-zA-Z]")) {letter.setError("Одна буква");return;}
            if(!Pupil.numberOK(p.phone)){phone.setError("Проверьте номер. После +993 нужно 8 цифр");return;}
            if(!p.second.isEmpty()&&!Pupil.numberOK(p.second)){second.setError("Проверьте номер");return;}
            if(p.second.equals(p.phone)){second.setError("Этот номер уже указан");return;}
            List<String> overlaps=new ArrayList<>();
            for(Pupil other:pupils) {
                if(other!=old&&!Collections.disjoint(other.numbers(),p.numbers())) overlaps.add(other.name+" · "+other.group);
                if(other!=old&&other.name.equalsIgnoreCase(p.name)&&other.group.equals(p.group)&&!Collections.disjoint(other.numbers(),p.numbers())) {
                    name.setError("Уже есть в журнале");return;
                }
            }
            Runnable commit=()->{
            before.clear();
            if(old!=null) pupils.remove(old);
            pupils.add(p);
            group=p.group;
            onlyAbsent=false;
            search.setText("");
            db.edit().putString("last",p.group).apply();
            save();
            if(v==dialog.getButton(-3)) {
                name.setText("");phone.setText("+993");phone.setSelection(4);second.setText("");name.requestFocus();
                toast("Сохранено • "+p.group);
            } else dialog.dismiss();
            };
            if(overlaps.isEmpty()) commit.run();
            else new Panel.Builder(this).icon(R.drawable.people).setTitle("Общий номер родителя?")
                .setMessage("Этот номер уже указан у следующих учеников:\n"+String.join("\n",overlaps)+"\nЕсли это одна семья, их SMS будут объединены при общей отправке.")
                .setPositiveButton("Одна семья",(dlg,i)->commit.run()).setNegativeButton("Исправить",null).show();
        };
        dialog.getButton(-1).setOnClickListener(submit);
        if(old==null) dialog.getButton(-3).setOnClickListener(submit);
        else dialog.getButton(-3).setOnClickListener(v->new Panel.Builder(this)
            .setTitle("Удалить из журнала?").setMessage(old.name+" • "+old.group+"\nТакже удалятся отметки за все даты.")
            .setNegativeButton("Отмена",null).setPositiveButton("Удалить",(d,i)->{
                before.clear();pupils.remove(old);
                SharedPreferences.Editor edit=db.edit();
                for(String key:db.getAll().keySet()) if(key.endsWith("/"+old.id)) edit.remove(key);
                edit.apply();
                save();
                dialog.dismiss();
            }).show());
    }
    @Override public void onRequestPermissionsResult(int code,String[] permissions,int[] results) {
        super.onRequestPermissionsResult(code,permissions,results);
        if(code==43) {
            if(results.length>0&&results[0]==PackageManager.PERMISSION_GRANTED) showCards();
            else {
                db.edit().putInt("sim",-1).apply();
                if(page==4) smsSettings();
                if(preview!=null&&preview.isShowing()) simChoice.setText(simLabel()+"  ▾");
                toast("Без доступа к SIM используется карта Android по умолчанию.");
            }
        }
        if(code==42) toast(results.length>0&&results[0]==PackageManager.PERMISSION_GRANTED
            ?"Разрешение получено. Нажмите «Отправить» ещё раз."
            :"SMS не отправлены. Разрешите отправку SMS в настройках приложения.");
    }
}
