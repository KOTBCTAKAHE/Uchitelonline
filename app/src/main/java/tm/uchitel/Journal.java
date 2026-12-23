package tm.uchitel;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.telephony.SmsManager;
import android.telephony.SubscriptionManager;
import android.text.*;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class Journal extends Activity {
    // Палитра. Светлая тема: серо-голубой фон, белые карточки, мягкие плашки внутри карточек.
    int PAPER=0xfff3f5fa, CARD=0xffffffff, TILE=0xfff1f3f8, LINE=0xffe4e8f0,
        INK=0xff141821, MUTED=0xff6b7280, WHITE=Color.WHITE,
        BLUE=0xff2f6fe4, PRIMARY=0xff2f6fe4, TINT=0xffeaf1ff,
        GREEN=0xff0b7a5c, MINT=0xffdff5ec,
        RED=0xffc2362c, ROSE=0xffffe8e6,
        AMBER=0xff8a5300, HONEY=0xffffefcc;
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
            greet();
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
        boolean calling=rolling!=null&&rolling.showing();
        if(calling) rolling.close();
        if(editing||reviewing||calling) toast("Урок сменился. Проверьте отметки ещё раз.");
        before.clear();
        hideSnack();
        lesson=next;
        shift=nextShift;
        day=now.toLocalDate();
        applyPlan();
        return true;
    }
    void updateSchedule() {
        if(page==0&&!Daily.schoolDay(LocalDate.now())) {
            schedule.setText("Сегодня выходной · отдыхайте");
            lessonButton.setVisibility(View.GONE);
            return;
        }
        lessonButton.setVisibility(View.VISIBLE);
        String live=Schedule.status(Schedule.minute(java.time.LocalTime.now()));
        schedule.setText(page==0&&automatic?live:shift+"-я смена · "+Schedule.range(shift,lesson)+" · выбрано вручную");
        lessonButton.setText("Урок "+lesson+"  ▾");
        lessonButton.setContentDescription("Сменить урок. Сейчас урок "+lesson+(automatic&&page==0?", автоматически":", вручную"));
    }
    ScrollView scroll;
    Panel preview;
    final SharedPreferences.OnSharedPreferenceChangeListener listener = (prefs,key) -> {
        if (key!=null && key.startsWith("sms/")) render();
    };

    // ---------- Небольшие помощники для разметки ----------
    int dp(int value) { return Math.round(value * getResources().getDisplayMetrics().density); }
    void pad(View v,int x,int y) { v.setPadding(dp(x),dp(y),dp(x),dp(y)); }
    void paint(View v,int color,int radius) {
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(color);
        bg.setCornerRadius(dp(radius));
        v.setBackground(bg);
    }
    void press(View v,int color,int radius) {
        GradientDrawable shape=new GradientDrawable();
        shape.setColor(color);
        shape.setCornerRadius(dp(radius));
        GradientDrawable mask=new GradientDrawable();
        mask.setColor(Color.WHITE);
        mask.setCornerRadius(dp(radius));
        v.setBackground(new RippleDrawable(ColorStateList.valueOf(dark?0x33ffffff:0x1f2f6fe4),shape,mask));
    }
    LinearLayout box(boolean vertical) {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(vertical ? LinearLayout.VERTICAL : LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }
    LinearLayout card() {
        LinearLayout c=box(true);
        paint(c,CARD,20);
        if(!dark) c.setElevation(dp(1));
        pad(c,16,14);
        return c;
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
    TextView title(String value,int size) {
        TextView t=label(value,size,INK,true);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setLetterSpacing(-0.02f);
        return t;
    }
    TextView caption(String value) {
        TextView t=label(value.toUpperCase(ru),12,MUTED,true);
        t.setLetterSpacing(0.06f);
        t.setPadding(dp(4),dp(18),dp(4),dp(8));
        return t;
    }
    TextView button(String title,int bg,int fg,Runnable action) {
        TextView b = label(title,15,fg,true);
        b.setGravity(Gravity.CENTER);
        b.setMinHeight(dp(48));
        b.setMinWidth(dp(48));
        press(b,bg,16);
        pad(b,14,8);
        b.setOnClickListener(v -> action.run());
        b.setFocusable(true);
        b.setClickable(true);
        return b;
    }
    void single(TextView t,int height) {
        t.setSingleLine();
        t.setMinHeight(dp(height));
    }
    void iconLeft(TextView t,int icon,int color) {
        t.setCompoundDrawablesRelativeWithIntrinsicBounds(icon,0,0,0);
        t.setCompoundDrawableTintList(ColorStateList.valueOf(color));
        t.setCompoundDrawablePadding(dp(8));
    }
    ImageView iconButton(int icon,String description,int bg,int fg,Runnable action) {
        ImageView b=new ImageView(this);
        b.setImageResource(icon);
        b.setColorFilter(fg);
        b.setScaleType(ImageView.ScaleType.CENTER);
        press(b,bg,16);
        b.setContentDescription(description);
        b.setFocusable(true);
        b.setClickable(true);
        b.setOnClickListener(v->action.run());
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
        e.setMinHeight(dp(50));
        e.setOnFocusChangeListener((v,focused)->{
            GradientDrawable shape=new GradientDrawable();
            shape.setCornerRadius(dp(14));
            shape.setColor(focused?TINT:TILE);
            shape.setStroke(dp(focused?2:1),focused?BLUE:LINE);
            v.setBackground(shape);
        });
        GradientDrawable shape=new GradientDrawable();
        shape.setCornerRadius(dp(14));
        shape.setColor(TILE);
        shape.setStroke(dp(1),LINE);
        e.setBackground(shape);
        pad(e,14,10);
        return e;
    }
    void toast(String message) { Toast.makeText(this,message,Toast.LENGTH_LONG).show(); }
    int avatarColor(String name,boolean text) {
        int[] light={0xffe3ecff,0xffe6f6ee,0xfffff0db,0xfff1e8ff,0xffffe6ee,0xffe0f4f7};
        int[] ink={0xff2457c5,0xff0e7a52,0xff9a5a00,0xff6b3fc4,0xffb4285c,0xff0c6f80};
        int[] night={0xff22345a,0xff173d31,0xff47351a,0xff35285a,0xff4a2333,0xff163f47};
        int[] nightInk={0xffa9c4ff,0xff8fe3bd,0xffffcf8a,0xffcdb6ff,0xffffa9c6,0xff8ce0ee};
        int i=Math.floorMod(name.hashCode(),light.length);
        return text?(dark?nightInk[i]:ink[i]):(dark?night[i]:light[i]);
    }
    TextView avatar(Pupil p,int size) {
        String initial=p.name.substring(0,p.name.offsetByCodePoints(0,1)).toUpperCase(ru);
        TextView a=label(initial,size>=44?18:16,avatarColor(p.name,true),true);
        a.setTypeface(Typeface.DEFAULT_BOLD);
        a.setGravity(Gravity.CENTER);
        press(a,avatarColor(p.name,false),size/2);
        a.setLayoutParams(new LinearLayout.LayoutParams(dp(size),dp(size)));
        return a;
    }

    // ---------- Экран ----------
    boolean big;
    @Override protected void attachBaseContext(Context base) {
        big=base.getSharedPreferences("journal",0).getBoolean("big",false);
        if(big) {
            android.content.res.Configuration config=new android.content.res.Configuration(base.getResources().getConfiguration());
            config.fontScale*=1.2f;
            base=base.createConfigurationContext(config);
        }
        super.attachBaseContext(base);
    }
    @Override public void onCreate(Bundle state) {
        db=getSharedPreferences("journal",0);
        dark=db.getBoolean("dark",false);
        if(dark) {
            setTheme(android.R.style.Theme_Material_NoActionBar);
            PAPER=0xff0e1218; CARD=0xff171d27; TILE=0xff212936; LINE=0xff2c3545;
            INK=0xfff1f4fb; MUTED=0xffa3afc2;
            TINT=0xff1d3354; BLUE=0xff6ea4ff; PRIMARY=0xff2f6fe4; MINT=0xff123c31; GREEN=0xff7ee2b8;
            ROSE=0xff4a2129; RED=0xffff9e9e; HONEY=0xff46351a; AMBER=0xffffcf7a;
        }
        turkmen=db.getBoolean("tm",false);
        smsLang=db.getInt("smsLang",BOTH);
        super.onCreate(state);
        getWindow().setStatusBarColor(PAPER);
        getWindow().setNavigationBarColor(CARD);
        getWindow().getDecorView().setSystemUiVisibility(dark?0:View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR |
            View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);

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
        stage=new FrameLayout(this);
        LinearLayout root=box(true);
        root.setBackgroundColor(PAPER);
        stage.addView(root);

        // Шапка: приветствие, название раздела и быстрые кнопки
        LinearLayout header=box(true);
        header.setPadding(dp(16),dp(6),dp(12),dp(6));
        greeting=label("",13,MUTED,true);
        greeting.setSingleLine();
        greeting.setEllipsize(TextUtils.TruncateAt.END);
        header.addView(greeting,-1,-2);
        LinearLayout titleRow=box(false);
        heading=title("",26);
        heading.setSingleLine();
        heading.setLetterSpacing(-0.03f);
        grow(titleRow,heading);
        date=button("Дата",CARD,BLUE,this::pickDay);
        date.setTextSize(14);
        pad(date,12,6);
        iconLeft(date,R.drawable.calendar,BLUE);
        date.setContentDescription("Выбрать дату");
        titleRow.addView(date);
        undo=button("↶",CARD,BLUE,this::undoChange);
        undo.setTextSize(20);
        pad(undo,0,0);
        undo.setContentDescription("Отменить последнюю отметку");
        titleRow.addView(undo,dp(48),dp(48));
        gap(titleRow,6);
        lens=iconButton(R.drawable.search,"Найти ученика",CARD,BLUE,this::toggleSearch);
        titleRow.addView(lens,dp(48),dp(48));
        gap(titleRow,6);
        add=button("＋ Ученик",PRIMARY,WHITE,()->form(null));
        add.setTextSize(14);
        pad(add,14,6);
        add.setContentDescription("Добавить ученика");
        titleRow.addView(add);
        header.addView(titleRow);
        root.addView(header);

        scroll=new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setClipToPadding(false);
        LinearLayout content=box(true);
        content.setPadding(dp(12),dp(4),dp(12),dp(18));
        scroll.addView(content);
        root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));

        // История: неделя и переключатель вида
        week=new HorizontalScrollView(this);
        week.setHorizontalScrollBarEnabled(false);
        days=box(false);
        week.addView(days);
        content.addView(week);
        historyMode=button("",CARD,BLUE,()->{
            byLesson=!byLesson;
            onlyAbsent=false;
            search.setText("");
            reset();
        });
        content.addView(historyMode);

        // Карточка урока: что идёт сейчас, какой класс и сколько отсутствует
        lessonCard=lessonCard();
        content.addView(lessonCard);

        tabStrip=new HorizontalScrollView(this);
        tabStrip.setHorizontalScrollBarEnabled(false);
        tabStrip.setClipToPadding(false);
        tabs=box(false);
        tabStrip.addView(tabs);
        content.addView(tabStrip);

        roster=box(true);
        shortcuts=box(false);
        roll=button("Перекличка",PRIMARY,WHITE,this::rollCall);
        everyone=button("Все здесь",MINT,GREEN,this::allPresent);
        everyone.setContentDescription("Отметить: все присутствуют");
        absentFilter=button("Нет",CARD,INK,()->{onlyAbsent=!onlyAbsent;render();});
        for(TextView b:new TextView[]{roll,everyone,absentFilter}) {
            b.setTextSize(14);
            single(b,46);
            pad(b,8,6);
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-2,-2,1);
            if(b!=absentFilter) lp.setMarginEnd(dp(6));
            shortcuts.addView(b,lp);
        }
        shortcuts.setPadding(0,0,0,dp(8));
        roster.addView(shortcuts);

        tools=box(false);
        search=field("Поиск","",InputType.TYPE_CLASS_TEXT);
        search.setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.search,0,0,0);
        search.setCompoundDrawableTintList(ColorStateList.valueOf(MUTED));
        search.setCompoundDrawablePadding(dp(8));
        search.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH);
        grow(tools,search);
        gap(tools,8);
        sortButton=iconButton(R.drawable.sort,"Сортировка",CARD,BLUE,this::chooseSort);
        tools.addView(sortButton,dp(50),dp(50));
        tools.setPadding(0,0,0,dp(8));
        roster.addView(tools);
        tip=tipCard();
        roster.addView(tip);
        contactTip=contactsTip();
        roster.addView(contactTip);
        list=box(true);
        roster.addView(list);
        content.addView(roster);
        settings=box(true);
        content.addView(settings);

        send=button("",PRIMARY,WHITE,this::review);
        send.setTextSize(16);
        iconLeft(send,R.drawable.mail,WHITE);
        if(!dark) send.setElevation(dp(3));
        LinearLayout.LayoutParams sendSize=new LinearLayout.LayoutParams(-1,dp(54));
        sendSize.setMargins(dp(14),dp(4),dp(14),dp(8));
        root.addView(send,sendSize);

        // Нижнее меню
        LinearLayout nav=box(false);
        GradientDrawable navBg=new GradientDrawable();
        navBg.setColor(CARD);
        navBg.setCornerRadii(new float[]{dp(24),dp(24),dp(24),dp(24),0,0,0,0});
        nav.setBackground(navBg);
        nav.setElevation(dp(10));
        nav.setPadding(dp(4),dp(6),dp(4),dp(6));
        int[] icons={R.drawable.journal,R.drawable.people,R.drawable.history,R.drawable.chart,R.drawable.gear};
        for(int i=0;i<items.length;i++) {
            final int index=i;
            LinearLayout item=box(true);
            item.setGravity(Gravity.CENTER);
            ImageView icon=art(icons[i]);
            icon.setScaleType(ImageView.ScaleType.CENTER);
            item.addView(icon,dp(58),dp(32));
            gap(item,2);
            TextView name=label(names[i],12,MUTED,true);
            name.setMaxLines(1);
            name.setGravity(Gravity.CENTER);
            name.setPadding(dp(3),0,dp(3),0);
            name.setAutoSizeTextTypeUniformWithConfiguration(9,12,1,android.util.TypedValue.COMPLEX_UNIT_SP);
            item.addView(name,-1,dp(big?21:18));
            item.setOnClickListener(v->navigate(index));
            item.setFocusable(true);
            item.setContentDescription(names[i]);
            grow(nav,item);
            items[i]=item;
            navIcons[i]=icon;
            navLabels[i]=name;
        }
        this.nav=nav;
        root.addView(nav);
        setContentView(stage);
        sortPupils();
        rebuildTabs();
        updates=new Updates(this);
        navigate(page);
        updates.check(false);
        if(state==null) welcome(stage);
        if(state==null&&!db.getBoolean(Tour.SEEN,false)) stage.postDelayed(()->{if(!isFinishing())showTour();},2100);
        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s,int a,int b,int c) {}
            public void onTextChanged(CharSequence s,int a,int b,int c) {}
            public void afterTextChanged(Editable s) { query=s.toString().trim().toLowerCase(ru);reset(); }
        });
    }
    LinearLayout lessonCard() {
        LinearLayout card=box(true);
        GradientDrawable bg=new GradientDrawable(GradientDrawable.Orientation.TL_BR,
            dark?new int[]{0xff27508f,0xff1a3466}:new int[]{0xff3b7fee,0xff2557d6});
        bg.setCornerRadius(dp(20));
        card.setBackground(bg);
        card.setClipToOutline(true);
        if(!dark) card.setElevation(dp(3));
        LinearLayout line=box(false);
        line.setPadding(dp(12),dp(10),dp(10),dp(8));
        ring=new Ring();
        line.addView(ring,dp(46),dp(46));
        gap(line,10);
        LinearLayout text=box(true);
        classLine=label("",18,WHITE,true);
        classLine.setTypeface(Typeface.DEFAULT_BOLD);
        classLine.setLetterSpacing(-0.02f);
        text.addView(classLine);
        schedule=label("",12,0xf2ffffff,false);
        schedule.setMaxLines(2);
        text.addView(schedule);
        grow(line,text);
        gap(line,6);
        lessonButton=label("",14,WHITE,true);
        lessonButton.setGravity(Gravity.CENTER);
        single(lessonButton,44);
        GradientDrawable chip=new GradientDrawable();
        chip.setColor(0x33ffffff);
        chip.setCornerRadius(dp(22));
        lessonButton.setBackground(new RippleDrawable(ColorStateList.valueOf(0x40ffffff),chip,null));
        lessonButton.setPadding(dp(12),0,dp(12),0);
        lessonButton.setOnClickListener(v->pickLesson());
        lessonButton.setFocusable(true);
        line.addView(lessonButton);
        card.addView(line);
        card.addView(new Ornament(this,0,0x59ffffff,0x33ffffff),-1,dp(12));
        card.setOnClickListener(v->{if(lessonButton.getVisibility()==View.VISIBLE)pickLesson();});
        return card;
    }
    void toggleSearch() {
        searchOpen=!searchOpen;
        android.view.inputmethod.InputMethodManager keys=getSystemService(android.view.inputmethod.InputMethodManager.class);
        if(searchOpen) {
            render();
            search.requestFocus();
            search.post(()->keys.showSoftInput(search,0));
        } else {
            keys.hideSoftInputFromWindow(search.getWindowToken(),0);
            search.clearFocus();
            search.setText("");
            render();
        }
    }
    RollCall rolling;
    void rollCall() {
        if(syncLesson()||!Daily.schoolDay(day)) {render();return;}
        hideSnack();
        rolling=new RollCall(this);
        rolling.show(stage);
    }
    LinearLayout tipCard() {
        LinearLayout c=box(false);
        paint(c,TINT,18);
        c.setPadding(dp(14),dp(12),dp(8),dp(12));
        c.setGravity(Gravity.TOP);
        ImageView i=art(R.drawable.help);
        i.setColorFilter(BLUE);
        c.addView(i,dp(22),dp(22));
        gap(c,10);
        LinearLayout text=box(true);
        text.addView(label("Как отмечать",15,INK,true));
        gap(text,3);
        TextView body=label("Нажмите на статус ученика — «Нет в школе», ещё раз — «Здесь». «⋯» — другие отметки. «Перекличка» покажет учеников по одному.",14,MUTED,false);
        body.setLineSpacing(dp(2),1);
        text.addView(body);
        gap(text,8);
        TextView ok=label("Понятно",14,BLUE,true);
        ok.setPadding(0,dp(4),dp(12),dp(4));
        ok.setOnClickListener(v->{db.edit().putBoolean("tipSeen",true).apply();render();});
        text.addView(ok);
        grow(c,text);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);
        lp.bottomMargin=dp(10);
        c.setLayoutParams(lp);
        return c;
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
            if(scanner!=null) scanner.resume();
            contacts.load(this::contactsChanged);
            schedule.removeCallbacks(tick);
            tick.run();
            render();
        }
    }
    @Override protected void onPause() {
        if(db!=null) db.unregisterOnSharedPreferenceChangeListener(listener);
        if(schedule!=null) schedule.removeCallbacks(tick);
        if(scanner!=null) scanner.pause();
        super.onPause();
    }
    Tour tour;
    void showTour() {
        if(tour!=null&&tour.showing()) return;
        hideSnack();
        tour=new Tour(this);
        tour.show(stage);
    }
    @Override public void onBackPressed() {
        if(tour!=null&&tour.showing()) {tour.close();return;}
        if(rolling!=null&&rolling.showing()) {rolling.close();return;}
        if(scanner!=null&&scanner.showing()) {scanner.close();return;}
        if(page==0&&searchOpen) {toggleSearch();return;}
        if(subPage) {preferences();return;}
        if(page!=0) {navigate(0);return;}
        super.onBackPressed();
    }
    final String[] names={"Журнал","Классы","История","Аналитика","Настройки"};
    final LinearLayout[] items=new LinearLayout[names.length];
    final ImageView[] navIcons=new ImageView[names.length];
    final TextView[] navLabels=new TextView[names.length];
    int page;
    boolean subPage;
    TextView heading,greeting,add,simChoice,classLine,roll,everyone;
    ImageView lens;
    LinearLayout tools,contactTip;
    boolean searchOpen;
    HorizontalScrollView week;
    LinearLayout days,nav,tip;
    FrameLayout stage;
    Updates updates;
    LocalDate paintedDay,paintedToday;
    LinearLayout lessonCard,roster,settings;
    Ring ring;

    String teacher() { return db.getString("teacher","Сельби Сапаровна").trim(); }
    void greet() {
        if(greeting==null) return;
        int hour=java.time.LocalTime.now().getHour();
        String hello=hour<5?"Доброй ночи":hour<12?"Доброе утро":hour<18?"Добрый день":"Добрый вечер";
        String name=teacher();
        greeting.setText(name.isEmpty()?hello:hello+", "+name);
        greeting.setVisibility(page==0?View.VISIBLE:View.GONE);
    }
    void welcome(FrameLayout stage) {
        LinearLayout cover=box(true);
        cover.setGravity(Gravity.CENTER);
        cover.setClickable(true);
        cover.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
            dark?new int[]{PAPER,TILE,PAPER}:new int[]{0xffdbe9ff,0xfffbfcff,0xffe3ecff}));
        FrameLayout scene=new FrameLayout(this);
        paint(scene,WHITE,28);
        scene.setClipToOutline(true);
        scene.setElevation(dp(6));
        ImageView art=art(R.drawable.campus);
        art.setScaleType(ImageView.ScaleType.CENTER_CROP);
        scene.addView(art,-1,-1);
        int width=Math.min(440,getResources().getConfiguration().screenWidthDp-48);
        cover.addView(scene,dp(width),dp(width/3));
        gap(cover,26);
        String name=teacher();
        TextView hello=label(name.isEmpty()?"Учитель онлайн":"Здравствуйте,",22,BLUE,true);
        TextView who=title(name.isEmpty()?"Здравствуйте!":name+"!",30);
        who.setGravity(Gravity.CENTER);
        who.setPadding(dp(24),0,dp(24),0);
        TextView today=label(LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, d MMMM",ru)),16,MUTED,false);
        cover.addView(hello,-2,-2);
        cover.addView(who,-2,-2);
        gap(cover,8);
        cover.addView(today,-2,-2);
        gap(cover,40);
        TextView credit=label("Создано Самуэлем",13,MUTED,true);
        credit.setAlpha(.75f);
        cover.addView(credit,-2,-2);
        FrameLayout splash=new FrameLayout(this);
        splash.addView(cover,-1,-1);
        int wool=dark?0xff5e1620:0xff8c1f2b;
        splash.addView(new Ornament(this,wool,0xfff3dfc1,0xffd98a3d),new FrameLayout.LayoutParams(-1,dp(30),Gravity.TOP));
        splash.addView(new Ornament(this,wool,0xfff3dfc1,0xffd98a3d),new FrameLayout.LayoutParams(-1,dp(30),Gravity.BOTTOM));
        stage.addView(splash,-1,-1);
        if(android.animation.ValueAnimator.areAnimatorsEnabled()) {
            art.setScaleX(1.16f);
            art.setScaleY(1.16f);
            art.animate().scaleX(1).scaleY(1).setDuration(1650).start();
            reveal(hello,130);
            reveal(who,320);
            reveal(today,480);
            reveal(credit,640);
        }
        Runnable dismiss=()->splash.animate().alpha(0).setDuration(280)
            .withEndAction(()->stage.removeView(splash)).start();
        cover.setOnClickListener(v->{cover.removeCallbacks(dismiss);dismiss.run();});
        cover.postDelayed(dismiss,1700);
    }
    void reveal(View view,int delay) {
        view.setTranslationY(dp(14));
        view.setAlpha(0f);
        view.animate().alpha(1).translationY(0).setStartDelay(delay).setDuration(330)
            .setInterpolator(new android.view.animation.DecelerateInterpolator()).start();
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
            animator.setDuration(450);
            animator.setInterpolator(new android.view.animation.DecelerateInterpolator());
            animator.addUpdateListener(a->{fraction=(float)a.getAnimatedValue();invalidate();});
            animator.start();
        }
        @Override protected void onDraw(Canvas c) {
            float s=getWidth()/2f,r=s-dp(3);
            brush.setStyle(Paint.Style.STROKE);
            brush.setStrokeCap(Paint.Cap.ROUND);
            brush.setStrokeWidth(dp(5));
            brush.setColor(0x33ffffff);
            c.drawCircle(s,s,r,brush);
            brush.setColor(fraction>=0.999f?0xff8ff0c6:Color.WHITE);
            if(fraction>0) c.drawArc(s-r,s-r,s+r,s+r,-90,360*fraction,false,brush);
            brush.setStyle(Paint.Style.FILL);
            brush.setColor(Color.WHITE);
            brush.setTypeface(Typeface.DEFAULT_BOLD);
            brush.setTextSize(dp(12));
            brush.setTextAlign(Paint.Align.CENTER);
            c.drawText(target<0?"—":Math.round(fraction*100)+"%",s,s-(brush.ascent()+brush.descent())/2,brush);
        }
    }
    void navigate(int next) {
        if(next==0 && page!=0) automatic=true;
        before.clear();
        hideSnack();
        subPage=false;
        if(next==2) {
            if(page!=2) day=LocalDate.now();
            day=Daily.latest(day);
            byLesson=false;
        }
        page=next;
        searchOpen=false;
        for(int i=0;i<items.length;i++) {
            boolean on=i==page;
            if(on) paint(navIcons[i],TINT,16); else navIcons[i].setBackground(null);
            items[i].setSelected(on);
            navIcons[i].setColorFilter(on?BLUE:MUTED);
            navLabels[i].setTextColor(on?BLUE:MUTED);
            navLabels[i].setTypeface(on?Typeface.DEFAULT_BOLD:Typeface.create("sans-serif-medium",Typeface.NORMAL));
        }
        heading.setText(names[page]);
        greet();
        date.setVisibility(page==2?View.VISIBLE:View.GONE);
        week.setVisibility(date.getVisibility());
        historyMode.setVisibility(date.getVisibility());
        add.setText(page==0?"＋":"＋ Ученик");
        add.setTextSize(page==0?20:14);
        pad(add,page==0?0:14,page==0?0:6);
        roster.setVisibility(page>=3?View.GONE:View.VISIBLE);
        settings.setVisibility(page>=3?View.VISIBLE:View.GONE);
        send.setVisibility(View.GONE);
        onlyAbsent=false;
        syncLesson();
        applyPlan();
        search.setText("");
        if(page==3) analytics();
        if(page==4) preferences();
        reset();
        reveal(scroll,0);
    }
    // Язык SMS: только русский, только туркменский или оба перевода в одном сообщении
    static final int RUSSIAN=0, TURKMEN=1, BOTH=2;
    int smsLang;
    static final String[] LANGUAGES={"Русский","Türkmençe","Оба языка"};
    boolean[] smsLanguages() { return smsLang==BOTH?new boolean[]{false,true}:new boolean[]{smsLang==TURKMEN}; }
    String message(Pupil p) {
        return message(p,reason(p),day);
    }
    String message(Pupil p,int type,LocalDate date) {
        List<String> parts=new ArrayList<>();
        for(boolean tm:smsLanguages())
            parts.add(p.fill(db.getString(templateKey(tm,type==0),defaultText(tm,type==0)),date,type,shift));
        return String.join("\n",parts);
    }
    String templateKey(boolean tm,boolean school) {
        return (tm?"tm/":"")+(school?"schoolText":"lessonText");
    }
    String defaultText(boolean tm,boolean school) {
        if(!tm) return Pupil.template(school?0:1);
        return "{дата} • {смена}-nji çalşyk • {имя} ({класс}) — "+
            (school?"şu gün mekdebe gelmedi.":"№ {урок} sapaga gatnaşmady.");
    }
    TextView back(String text) {
        TextView b=label("‹  "+text,15,BLUE,true);
        b.setMinHeight(dp(44));
        b.setGravity(Gravity.CENTER_VERTICAL);
        b.setPadding(dp(4),0,dp(12),0);
        b.setOnClickListener(v->preferences());
        return b;
    }
    void smsSettings() {
        subPage=true;
        settings.removeAllViews();
        gap(settings,4);
        settings.addView(back("Настройки"),-2,-2);
        settings.addView(caption("Язык рассылки"));
        LinearLayout languages=box(false);
        paint(languages,TILE,18);
        pad(languages,4,4);
        for(int i=0;i<3;i++) {
            int lang=i;
            boolean on=smsLang==lang;
            TextView b=button(LANGUAGES[i],on?CARD:TILE,on?BLUE:MUTED,()->{
                smsLang=lang;
                turkmen=lang==TURKMEN;
                db.edit().putInt("smsLang",lang).putBoolean("tm",turkmen).apply();
                smsSettings();
            });
            b.setTextSize(14);
            pad(b,6,8);
            if(on&&!dark) b.setElevation(dp(1));
            b.setSelected(on);
            grow(languages,b);
        }
        settings.addView(languages);
        LinearLayout sample=card();
        gap(settings,10);
        sample.addView(label("Так получат родители",14,MUTED,true));
        gap(sample,8);
        Pupil demo=new Pupil("sample","Иванова Айгуль","7А","+99361000000");
        TextView bubble=label(message(demo,0,LocalDate.now()),15,INK,false);
        bubble.setLineSpacing(dp(2),1);
        paint(bubble,TINT,16);
        pad(bubble,12,10);
        sample.addView(bubble);
        if(smsLang==BOTH) {
            gap(sample,8);
            sample.addView(label("В одном SMS оба перевода: сначала русский, затем туркменский. Такое сообщение длиннее, и оператор может посчитать его за 2–3 SMS.",13,MUTED,false));
        }
        settings.addView(sample);
        settings.addView(caption("SIM-карта для отправки"));
        LinearLayout simCard=card();
        simCard.addView(row(R.drawable.mail,"Отправлять с карты",simLabel(),this::chooseSim));
        settings.addView(simCard);
        settings.addView(caption("Шаблоны сообщений"));
        TextView hint=label("Вставьте {имя}, {класс}, {дата}, {смена} или {урок} — они заменятся данными ученика. Номер урока нужен только для пропуска занятия.",14,MUTED,false);
        hint.setLineSpacing(dp(2),1);
        hint.setPadding(dp(4),0,dp(4),dp(10));
        settings.addView(hint);
        for(boolean tm:smsLanguages()) {
            if(smsLang==BOTH) {
                TextView lang=title(tm?"Türkmençe":"Русский",17);
                lang.setPadding(dp(4),dp(4),dp(4),dp(10));
                settings.addView(lang);
            }
            editor(tm,true);
            editor(tm,false);
        }
        TextView note=label("Статус SMS виден в журнале рядом с учеником. При ошибке проверьте причину перед повторной отправкой.",14,MUTED,false);
        note.setPadding(dp(4),dp(4),dp(4),dp(12));
        settings.addView(note);
    }
    void editor(boolean tm,boolean school) {
        String key=templateKey(tm,school), original=defaultText(tm,school);
        LinearLayout card=card();
        LinearLayout head=box(false);
        View dot=new View(this);
        paint(dot,school?RED:AMBER,5);
        head.addView(dot,dp(10),dp(10));
        gap(head,8);
        head.addView(label(tm?(school?"Mekdebe gelmedi":"Sapaga gatnaşmady"):(school?"Нет в школе":"Нет на уроке"),17,INK,true));
        card.addView(head);
        gap(card,10);
        EditText text=field("Текст сообщения",db.getString(key,original),InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        text.setSingleLine(false);
        text.setMinLines(3);
        text.setGravity(Gravity.TOP);
        text.setFilters(new InputFilter[]{new InputFilter.LengthFilter(420)});
        card.addView(text);
        gap(card,10);
        Pupil sample=new Pupil("sample","Иванова Айгуль","7А","+99361000000");
        TextView example=label("",13,MUTED,false);
        Runnable refresh=()->example.setText("Пример: "+sample.fill(text.getText().toString(),LocalDate.now(),school?0:lesson,shift));
        refresh.run();
        text.addTextChangedListener(new TextWatcher(){
            public void beforeTextChanged(CharSequence s,int a,int b,int c){}
            public void onTextChanged(CharSequence s,int a,int b,int c){}
            public void afterTextChanged(Editable s){refresh.run();}
        });
        card.addView(example);
        gap(card,10);
        LinearLayout actions=box(false);
        grow(actions,button("Сбросить",TILE,BLUE,()->text.setText(original)));
        gap(actions,8);
        grow(actions,button("Сохранить",PRIMARY,WHITE,()->{
            String value=text.getText().toString().trim();
            if(!Pupil.validTemplate(value,school)) {
                text.setError(school?"Укажите {имя}. Уберите {урок} и неизвестные поля.":"Укажите {имя} и {урок}. Уберите неизвестные поля.");
                return;
            }
            db.edit().putString(key,value).apply();
            snack("Шаблон сохранён",null);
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
                if(page==4&&subPage) smsSettings();
                if(preview!=null&&preview.isShowing()) simChoice.setText(simLabel()+"  ▾");
            }).show();
    }
    void reset() { scroll.scrollTo(0,0);render(); }
    void drawWeek(LocalDate today) {
        if(day.equals(paintedDay)&&today.equals(paintedToday)) return;
        paintedDay=day;
        paintedToday=today;
        days.removeAllViews();
        days.setPadding(0,dp(4),0,dp(12));
        LocalDate first=day.minusDays(day.getDayOfWeek().getValue()-1);
        String[] shortNames={"Пон","Вто","Сре","Чет","Пят","Суб"};
        int width=Math.max(dp(48),(getResources().getDisplayMetrics().widthPixels-dp(28)-dp(6*5))/6);
        for(int i=0;i<6;i++) {
            LocalDate value=first.plusDays(i);
            boolean selected=value.equals(day);
            LinearLayout cell=box(true);
            cell.setGravity(Gravity.CENTER);
            press(cell,selected?BLUE:CARD,16);
            if(!dark&&!selected) cell.setElevation(dp(1));
            cell.addView(label(shortNames[i],13,selected?0xe6ffffff:MUTED,true),-2,-2);
            gap(cell,2);
            TextView number=label(String.valueOf(value.getDayOfMonth()),20,selected?WHITE:INK,true);
            number.setTypeface(Typeface.DEFAULT_BOLD);
            cell.addView(number,-2,-2);
            View mark=new View(this);
            paint(mark,value.equals(today)?(selected?WHITE:BLUE):Color.TRANSPARENT,3);
            gap(cell,3);
            cell.addView(mark,dp(5),dp(5));
            cell.setSelected(selected);
            cell.setFocusable(true);
            cell.setContentDescription(value.format(DateTimeFormatter.ofPattern("EEEE, d MMMM",ru)));
            cell.setEnabled(!value.isAfter(today));
            cell.setAlpha(cell.isEnabled()?1f:0.4f);
            cell.setOnClickListener(v->selectDay(value));
            days.addView(cell,width,dp(72));
            if(i<5) gap(days,6);
            if(selected) week.post(()->week.scrollTo(Math.max(0,cell.getRight()-week.getWidth()),0));
        }
    }
    @Override protected void onActivityResult(int request,int result,Intent data) {
        super.onActivityResult(request,result,data);
        if(result==RESULT_OK&&data!=null) {
            if(request==81)importContact(data.getData());
            if(request==82)saveReport(data.getData());
            if(request==83)writeBackup(data.getData());
            if(request==84)readBackup(data.getData());
            if(request==85)readClasses(data.getData());
            if(request==86)writeSample(data.getData());
            if(request==87)readQr(data.getData());
        }
        if(request==Updates.PERMISSION && updates!=null) updates.resumeInstall();
    }
    boolean byLesson=false;
    TextView historyMode;
    ImageView sortButton;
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
        pad(panel,12,8);
        ScrollView viewport=new ScrollView(this);
        viewport.addView(panel);
        Panel dialog=new Panel.Builder(this).icon(R.drawable.calendar).setTitle("Выберите дату").setView(viewport)
            .setNegativeButton("Закрыть",null)
            .setPositiveButton("Сегодня",(d,i)->selectDay(Daily.latest(LocalDate.now()))).create();
        month(panel,dialog,day.withDayOfMonth(1));
        dialog.show();
    }
    void month(LinearLayout panel,Panel dialog,LocalDate first) {
        panel.removeAllViews();
        LinearLayout top=box(false);
        top.addView(button("‹",TILE,BLUE,()->month(panel,dialog,first.minusMonths(1))));
        String name=first.format(DateTimeFormatter.ofPattern("LLLL yyyy",ru));
        TextView title=title(name.substring(0,1).toUpperCase(ru)+name.substring(1),18);
        title.setGravity(Gravity.CENTER);
        grow(top,title);
        TextView next=button("›",TILE,BLUE,()->month(panel,dialog,first.plusMonths(1)));
        next.setEnabled(!first.plusMonths(1).isAfter(LocalDate.now()));
        next.setAlpha(next.isEnabled()?1f:0.3f);
        top.addView(next);
        panel.addView(top);
        LinearLayout labels=box(false);
        for(String n:new String[]{"Пн","Вт","Ср","Чт","Пт","Сб"}) {
            TextView t=label(n,13,MUTED,true);
            t.setGravity(Gravity.CENTER);
            pad(t,0,10);
            grow(labels,t);
        }
        panel.addView(labels);
        LocalDate today=LocalDate.now();
        LocalDate start=first.minusDays(first.getDayOfWeek().getValue()-1);
        if(!Daily.schoolDay(first)) start=first.plusDays(1);
        for(;!start.isAfter(first.plusMonths(1).minusDays(1));start=start.plusWeeks(1)) {
            LinearLayout row=box(false);
            for(int i=0;i<6;i++) {
                LocalDate value=start.plusDays(i);
                boolean chosen=value.equals(day), inMonth=value.getMonth()==first.getMonth();
                TextView cell=button(inMonth?""+value.getDayOfMonth():"",
                    chosen?BLUE:value.equals(today)?TINT:Color.TRANSPARENT,chosen?WHITE:value.equals(today)?BLUE:INK,()->{dialog.dismiss();selectDay(value);});
                pad(cell,0,0);
                cell.setTextSize(16);
                cell.setEnabled(inMonth&&!value.isAfter(today));
                if(!cell.isEnabled()) cell.setAlpha(.28f);
                LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(46),1);
                lp.setMargins(dp(2),dp(2),dp(2),dp(2));
                row.addView(cell,lp);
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
                b.setTextSize(16);
                b.setMinHeight(dp(50));
                b.setTextColor(INK);
                b.setButtonTintList(ColorStateList.valueOf(BLUE));
                b.setPadding(dp(8),0,0,0);
                options.addView(b);
                if(flags[i]==(n==0)) options.check(b.getId());
            }
            options.setOnCheckedChangeListener((v,id)->flags[index]=id==v.getChildAt(0).getId());
            paint(options,TILE,16);
            pad(options,10,2);
            gap(body,7);
            body.addView(options);
            gap(body,14);
        }
        ScrollView viewport=new ScrollView(this);
        viewport.addView(body);
        new Panel.Builder(this).icon(R.drawable.sort).setTitle("Сортировка").setView(viewport)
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
        TextView heading=title("",18);
        heading.setPadding(dp(4),dp(6),dp(4),dp(4));
        list.addView(heading);
        LinearLayout group=null;
        for(Pupil p:pupils) {
            if(!p.name.toLowerCase(ru).contains(query)) continue;
            String detail=Daily.details(p,day,key->db.getBoolean("away/"+key,false));
            if(detail.isEmpty()) continue;
            if(!previous.equals(p.group)||group==null) {
                previous=p.group;
                list.addView(caption(p.group+" класс"));
                group=card();
                pad(group,6,4);
                list.addView(group);
            } else {
                View line=new View(this);
                line.setBackgroundColor(LINE);
                LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(1));
                lp.setMarginStart(dp(62));
                group.addView(line,lp);
            }
            count++;
            LinearLayout row=box(false);
            pad(row,10,10);
            row.addView(avatar(p,40));
            gap(row,12);
            LinearLayout text=box(true);
            text.addView(label(p.name,16,INK,true));
            gap(text,2);
            text.addView(label(detail,14,detail.contains("нет в школе")?RED:AMBER,false));
            grow(row,text);
            press(row,CARD,14);
            row.setOnClickListener(v->profile(p));
            group.addView(row);
        }
        heading.setText((query.isEmpty()?"Отсутствовали":"Найдено")+" · "+count);
        if(count==0) empty(R.drawable.books,query.isEmpty()?"Все были на месте":"Никого не нашли",
            query.isEmpty()?"За этот день нет отметок об отсутствии.":"Проверьте написание имени.");
    }
    void empty(int picture,String head,String body) {
        LinearLayout c=card();
        c.setGravity(Gravity.CENTER_HORIZONTAL);
        pad(c,20,22);
        c.addView(art(picture),-1,dp(110));
        gap(c,10);
        TextView t=title(head,20);
        t.setGravity(Gravity.CENTER);
        c.addView(t);
        if(body!=null) {
            gap(c,6);
            TextView b=label(body,15,MUTED,false);
            b.setGravity(Gravity.CENTER);
            b.setLineSpacing(dp(2),1);
            c.addView(b);
        }
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);
        lp.topMargin=dp(6);
        list.addView(c,lp);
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
        Map<String,Integer> groups=new LinkedHashMap<>();
        for(Pupil p:pupils) groups.merge(p.group,1,Integer::sum);
        if(!groups.containsKey(group)) group=groups.isEmpty()?"":groups.keySet().iterator().next();
        db.edit().putString("group",group).apply();
        tabStrip.setVisibility(groups.isEmpty()?View.GONE:View.VISIBLE);
        tabs.setPadding(dp(2),dp(8),dp(2),dp(8));
        for(Map.Entry<String,Integer> e:groups.entrySet()) {
            String g=e.getKey();
            boolean active=g.equals(group);
            TextView t=button(g,active?INK:CARD,active?(dark?PAPER:WHITE):INK,()->{
                before.clear();
                hideSnack();
                group=g;
                onlyAbsent=false;
                search.setText("");
                rebuildTabs();
                reset();
                reveal(list,0);
            });
            if(active&&dark) {press(t,PRIMARY,16);t.setTextColor(WHITE);}
            if(!active&&!dark) t.setElevation(dp(1));
            SpannableString text=new SpannableString(g+"  "+e.getValue());
            text.setSpan(new android.text.style.ForegroundColorSpan(active?0xb3ffffff:MUTED),g.length(),text.length(),0);
            text.setSpan(new android.text.style.RelativeSizeSpan(.8f),g.length(),text.length(),0);
            t.setText(text);
            t.setContentDescription(g+", учеников: "+e.getValue());
            t.setSelected(active);
            t.setMinHeight(dp(44));
            t.setMinWidth(dp(64));
            t.setTextSize(17);
            tabs.addView(t);
            gap(tabs,8);
            if(active) tabStrip.post(()->tabStrip.smoothScrollTo(t.getLeft()-(tabStrip.getWidth()-t.getWidth())/2,0));
        }
    }
    void pickLesson() {
        if(!Daily.schoolDay(day)) return;
        boolean live=page==0 && day.equals(LocalDate.now());
        int offset=live?1:0;
        String[] choices=new String[2*Schedule.COUNT+offset];
        if(live) choices[0]="Авто — по времени звонков";
        for(int s=1;s<=2;s++) for(int n=1;n<=Schedule.COUNT;n++)
            choices[(s-1)*Schedule.COUNT+n-1+offset]=s+"-я смена · "+n+" урок · "+Schedule.range(s,n);
        sheet=new Panel.Builder(this).icon(R.drawable.calendar).setTitle("Смена и урок")
            .setSingleChoiceItems(choices,live&&automatic?0:(shift-1)*Schedule.COUNT+lesson-1+offset,(d,i)->{
                automatic=live&&i==0;
                before.clear();
                hideSnack();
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
        LinearLayout body=box(true);
        pad(body,16,6);
        ScrollView viewport=new ScrollView(this);
        viewport.addView(body);
        new Panel.Builder(this).icon(R.drawable.calendar).setTitle("Расписание классов").setView(viewport)
            .setPositiveButton("Готово",null).show();
        fillTimetable(body,classes,weekday,half);
    }
    void fillTimetable(LinearLayout body,String[] classes,int weekday,int half) {
        body.removeAllViews();
        String[] weekdays={"Пн","Вт","Ср","Чт","Пт","Сб"};
        String[] full={"Понедельник","Вторник","Среда","Четверг","Пятница","Суббота"};
        LinearLayout dayRow=box(false);
        paint(dayRow,TILE,16);
        pad(dayRow,3,3);
        for(int i=1;i<=6;i++) {
            int d=i;
            boolean on=d==weekday;
            TextView b=button(weekdays[i-1],on?BLUE:TILE,on?WHITE:INK,()->fillTimetable(body,classes,d,half));
            pad(b,0,0);
            b.setTextSize(14);
            b.setContentDescription(full[i-1]);
            b.setSelected(on);
            grow(dayRow,b);
        }
        body.addView(dayRow);
        gap(body,8);
        LinearLayout shifts=box(false);
        paint(shifts,TILE,16);
        pad(shifts,3,3);
        for(int i=1;i<=2;i++){
            int s=i;
            boolean on=s==half;
            TextView b=button(s+"-я смена",on?CARD:TILE,on?BLUE:MUTED,()->fillTimetable(body,classes,weekday,s));
            if(on&&!dark) b.setElevation(dp(1));
            b.setSelected(on);
            grow(shifts,b);
        }
        body.addView(shifts);
        TextView head=label(full[weekday-1]+" · "+half+"-я смена",14,MUTED,true);
        head.setPadding(dp(4),dp(14),dp(4),dp(6));
        body.addView(head);
        for(int n=1;n<=6;n++) {
            final int lessonNo=n;
            String key=Book.slot(weekday,half,n);
            String chosen=db.getString(key,"");
            LinearLayout row=box(false);
            pad(row,4,6);
            TextView number=label(""+n,15,BLUE,true);
            number.setGravity(Gravity.CENTER);
            paint(number,TINT,16);
            row.addView(number,dp(32),dp(32));
            gap(row,10);
            grow(row,label(Schedule.range(half,n),15,INK,true));
            TextView select=button((chosen.isEmpty()?"Нет занятия":chosen)+"  ▾",chosen.isEmpty()?TILE:TINT,chosen.isEmpty()?MUTED:BLUE,()->{});
            select.setMinWidth(dp(130));
            select.setTextSize(15);
            select.setOnClickListener(v->new Panel.Builder(this).icon(R.drawable.people).setTitle("Урок "+lessonNo+" · "+full[weekday-1])
                .setSingleChoiceItems(classes,Math.max(0,Arrays.asList(classes).indexOf(db.getString(key,"Нет занятия"))),(d,i)->{
                    if(i==0) db.edit().remove(key).apply(); else db.edit().putString(key,classes[i]).apply();
                    fillTimetable(body,classes,weekday,half);
                }).show());
            row.addView(select);
            body.addView(row);
        }
        gap(body,10);
        TextView hint=label("Классы берутся из списка учеников. Выбор сохраняется сразу. В режиме «Авто» журнал сам откроет нужный класс, когда начнётся урок.",14,MUTED,false);
        hint.setLineSpacing(dp(2),1);
        body.addView(hint);
    }
    LinearLayout row(int icon,String head,String sub,Runnable action) {
        LinearLayout r=box(false);
        r.setMinimumHeight(dp(60));
        r.setPadding(dp(6),dp(8),dp(6),dp(8));
        press(r,CARD,14);
        ImageView badge=art(icon);
        badge.setColorFilter(BLUE);
        badge.setScaleType(ImageView.ScaleType.CENTER);
        paint(badge,TINT,14);
        r.addView(badge,dp(42),dp(42));
        gap(r,14);
        LinearLayout text=box(true);
        text.addView(label(head,16,INK,true));
        if(sub!=null&&!sub.isEmpty()) {
            gap(text,2);
            TextView s=label(sub,13,MUTED,false);
            s.setMaxLines(2);
            text.addView(s);
        }
        grow(r,text);
        if(action!=null) {
            ImageView go=art(R.drawable.next);
            go.setColorFilter(MUTED);
            r.addView(go,dp(20),dp(20));
            r.setOnClickListener(v->action.run());
            r.setFocusable(true);
        }
        return r;
    }
    void divider(LinearLayout parent) {
        View line=new View(this);
        line.setBackgroundColor(LINE);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(1));
        lp.setMarginStart(dp(62));
        parent.addView(line,lp);
    }
    void preferences() {
        subPage=false;
        settings.removeAllViews();
        settings.addView(caption("Работа"));
        LinearLayout work=card();
        pad(work,6,6);
        work.addView(row(R.drawable.calendar,"Расписание классов","Какой класс на каком уроке — журнал откроет его сам",
            ()->timetable(Math.min(6,LocalDate.now().getDayOfWeek().getValue()),shift)));
        divider(work);
        work.addView(row(R.drawable.mail,"SMS · шаблоны и SIM",(smsLang==BOTH?"Русский + Türkmençe":LANGUAGES[smsLang])+" · "+simLabel(),this::smsSettings));
        divider(work);
        boolean named=contacts.allowed();
        work.addView(row(R.drawable.phone,"Имена родителей из контактов",named?"Включены · найдено: "+contacts.names.size():"Выключены · нажмите, чтобы включить",named?null:this::askContacts));
        settings.addView(work);

        settings.addView(caption("Оформление"));
        LinearLayout look=card();
        pad(look,6,6);
        String name=teacher();
        look.addView(row(R.drawable.people,"Имя для приветствия",name.isEmpty()?"Не указано":name,this::askName));
        divider(look);
        LinearLayout theme=row(R.drawable.moon,"Тёмная тема",dark?"Включена · бережёт глаза вечером":"Выключена",null);
        Switch toggle=new Switch(this);
        toggle.setChecked(dark);
        toggle.setContentDescription("Тёмная тема");
        toggle.setOnCheckedChangeListener((v,on)->{db.edit().putBoolean("dark",on).apply();recreate();});
        theme.addView(toggle);
        theme.setOnClickListener(v->toggle.toggle());
        theme.setFocusable(true);
        look.addView(theme);
        divider(look);
        LinearLayout large=row(R.drawable.book,"Крупный текст",big?"Включён":"Выключен",null);
        Switch largeToggle=new Switch(this);
        largeToggle.setChecked(big);
        largeToggle.setContentDescription("Крупный текст");
        largeToggle.setOnCheckedChangeListener((v,on)->{db.edit().putBoolean("big",on).apply();recreate();});
        large.addView(largeToggle);
        large.setOnClickListener(v->largeToggle.toggle());
        large.setFocusable(true);
        look.addView(large);
        settings.addView(look);

        settings.addView(caption("Помощь"));
        LinearLayout help=card();
        pad(help,6,6);
        help.addView(row(R.drawable.play,"Видеоинструкция","Как пользоваться приложением — за 1 минуту",this::showTour));
        divider(help);
        help.addView(row(R.drawable.help,"Как отмечать учеников","Короткая памятка по перекличке и SMS",this::guide));
        settings.addView(help);

        settings.addView(caption("Резервная копия"));
        LinearLayout backup=card();
        pad(backup,6,6);
        backup.addView(row(R.drawable.update,"Сохранить копию журнала","Ученики, отметки, расписание и шаблоны в одном файле",this::exportBackup));
        divider(backup);
        backup.addView(row(R.drawable.history,"Восстановить из копии","Перенос на новый телефон или после переустановки",this::importBackup));
        settings.addView(backup);

        settings.addView(caption("Приложение"));
        LinearLayout updateBox=box(true);
        updates.panel(updateBox);
        settings.addView(updateBox);
        TextView credit=label("Учитель онлайн · Создано Самуэлем",13,MUTED,true);
        credit.setGravity(Gravity.CENTER);
        credit.setAlpha(.8f);
        credit.setPadding(0,dp(18),0,dp(8));
        credit.setSoundEffectsEnabled(false);
        credit.setOnClickListener(v->serviceTap());
        settings.addView(credit,-1,-2);
    }
    void askName() {
        LinearLayout body=box(true);
        pad(body,18,6);
        EditText name=field("Например, Сельби Сапаровна",teacher(),InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        name.setFilters(new InputFilter[]{new InputFilter.LengthFilter(40)});
        body.addView(name);
        gap(body,8);
        body.addView(label("Показывается в приветствии на главном экране. Оставьте пустым, чтобы не показывать.",14,MUTED,false));
        new Panel.Builder(this).icon(R.drawable.people).setTitle("Как к вам обращаться?").setView(body)
            .setNegativeButton("Отмена",null).setPositiveButton("Сохранить",(d,i)->{
                db.edit().putString("teacher",name.getText().toString().trim().replaceAll("\\s+"," ")).apply();
                greet();
                preferences();
            }).show();
    }
    void guide() {
        LinearLayout body=box(true);
        pad(body,18,4);
        String[][] steps={
            {"Здесь","Нажмите на зелёный статус — ученик станет «Нет в школе» на всю смену.",""+GREEN},
            {"Нет в школе","Нажмите ещё раз — отметка снимется. Если урок не первый, журнал запишет «пришёл с этого урока».",""+RED},
            {"⋯  Другие отметки","Пропуск одного урока, опоздание, «пришёл с урока…» и карточка ученика.",""+BLUE},
            {"Перекличка","Ученики по одному и две большие кнопки: «Здесь» и «Нет». Отметки сохраняются сразу.",""+BLUE},
            {"↶  Отменить","Если ошиблись, нажмите «Отменить» во всплывающей полосе внизу или «↶» вверху.",""+BLUE},
            {"Проверить SMS","Кнопка внизу журнала. Сначала покажет все сообщения — лишние можно снять галочкой.",""+BLUE}};
        for(String[] s:steps) {
            LinearLayout c=box(true);
            paint(c,TILE,16);
            pad(c,14,12);
            c.addView(label(s[0],16,Integer.parseInt(s[2]),true));
            gap(c,4);
            TextView t=label(s[1],15,INK,false);
            t.setLineSpacing(dp(2),1);
            c.addView(t);
            body.addView(c);
            gap(body,8);
        }
        body.addView(label("Класс открывается сам по расписанию (Настройки → Расписание классов). Время уроков определяется по часам телефона.",14,MUTED,false));
        ScrollView viewport=new ScrollView(this);
        viewport.addView(body);
        new Panel.Builder(this).icon(R.drawable.help).setTitle("Как отмечать").setView(viewport)
            .setNeutralButton("Показать подсказку в журнале",(d,i)->{db.edit().remove("tipSeen").apply();snack("Подсказка снова появится в журнале",null);})
            .setPositiveButton("Понятно",null).show();
    }
    Book.Summary summary(Pupil p,java.time.YearMonth month) {
        return new Book.Summary(p,month,key->db.getBoolean(key,false));
    }
    // ---------- Родители: имя из контактов и звонок ----------
    final Contacts contacts=new Contacts(this);
    void contactsChanged() {
        render();
        if(page==4&&!subPage) preferences();
    }
    void askContacts() {
        db.edit().putBoolean("contactsAsked",true).apply();
        if(contacts.allowed()) {contacts.load(this::contactsChanged);return;}
        requestPermissions(new String[]{Manifest.permission.READ_CONTACTS},45);
    }
    /** Открывает набор с готовым номером: случайное нажатие ещё не звонок. */
    void dial(String number) {
        try {startActivity(new Intent(Intent.ACTION_DIAL,Uri.fromParts("tel",number,null)));}
        catch(RuntimeException e) {toast("На этом устройстве нельзя позвонить");}
    }
    void call(Pupil p) {
        List<String> numbers=p.numbers();
        if(numbers.size()==1) {dial(numbers.get(0));return;}
        String[] choices=new String[numbers.size()];
        for(int i=0;i<choices.length;i++) choices[i]=contacts.full(numbers.get(i));
        new Panel.Builder(this).icon(R.drawable.phone).setTitle("Кому позвонить?")
            .setItems(choices,(d,i)->dial(numbers.get(i))).setNegativeButton("Отмена",null).show();
    }
    String parents(Pupil p) {
        List<String> known=new ArrayList<>();
        for(String n:p.numbers()) if(!contacts.name(n).isEmpty()) known.add(contacts.name(n));
        return String.join(", ",known);
    }
    TextView callChip(Pupil p) {
        String who=parents(p);
        TextView chip=button(who.isEmpty()?"Позвонить родителям":who,TILE,BLUE,()->call(p));
        chip.setTextSize(14);
        single(chip,44);
        chip.setEllipsize(TextUtils.TruncateAt.END);
        chip.setGravity(Gravity.CENTER_VERTICAL|Gravity.START);
        pad(chip,12,4);
        iconLeft(chip,R.drawable.phone,GREEN);
        chip.setContentDescription("Позвонить родителям: "+p.name+(who.isEmpty()?"":". "+who));
        return chip;
    }
    LinearLayout contactsTip() {
        LinearLayout c=box(true);
        paint(c,TINT,18);
        pad(c,14,12);
        c.addView(label("Показывать имена родителей?",15,INK,true));
        gap(c,3);
        TextView body=label("Если номер есть в контактах телефона, рядом с учеником будет имя, например «Мама Батыра». Контакты никуда не отправляются.",14,MUTED,false);
        body.setLineSpacing(dp(2),1);
        c.addView(body);
        gap(c,8);
        LinearLayout actions=box(false);
        grow(actions,button("Не сейчас",CARD,MUTED,()->{db.edit().putBoolean("contactsAsked",true).apply();render();}));
        gap(actions,8);
        grow(actions,button("Показывать",PRIMARY,WHITE,this::askContacts));
        c.addView(actions);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);
        lp.bottomMargin=dp(10);
        c.setLayoutParams(lp);
        return c;
    }
    void profile(Pupil p) {
        java.time.YearMonth m=page==3?monthShown:java.time.YearMonth.from(day);
        Book.Summary s=summary(p,m);
        LinearLayout body=box(true);
        pad(body,18,4);
        String monthName=m.format(DateTimeFormatter.ofPattern("LLLL yyyy",ru));
        body.addView(label(monthName.substring(0,1).toUpperCase(ru)+monthName.substring(1),14,MUTED,true));
        gap(body,8);
        body.addView(tiles(new int[]{s.days,s.full,s.lessons,s.late}));
        gap(body,12);
        if(s.details.isEmpty()) body.addView(label("Пропусков и опозданий за этот месяц нет.",15,MUTED,false));
        for(String line:s.details) {
            TextView t=label(line,15,INK,false);
            paint(t,TILE,12);
            pad(t,12,9);
            body.addView(t);
            gap(body,6);
        }
        gap(body,6);
        body.addView(label("Родители",14,MUTED,true));
        for(String number:p.numbers()) {
            gap(body,6);
            String known=contacts.name(number);
            LinearLayout line=box(false);
            paint(line,TILE,14);
            line.setPadding(dp(12),dp(8),dp(8),dp(8));
            LinearLayout who=box(true);
            who.addView(label(known.isEmpty()?number:known,16,INK,true));
            if(!known.isEmpty()) who.addView(label(number,14,MUTED,false));
            grow(line,who);
            gap(line,8);
            TextView ring=button("Позвонить",MINT,GREEN,()->dial(number));
            iconLeft(ring,R.drawable.phone,GREEN);
            ring.setTextSize(14);
            single(ring,46);
            pad(ring,12,4);
            ring.setContentDescription("Позвонить: "+contacts.full(number));
            line.addView(ring);
            body.addView(line);
        }
        ScrollView viewport=new ScrollView(this);
        viewport.addView(body);
        new Panel.Builder(this).icon(R.drawable.chart).setTitle(p.name+" · "+p.group).setView(viewport)
            .setPositiveButton("Закрыть",null).setNeutralButton("Изменить",(d,i)->form(p)).show();
    }
    LinearLayout tiles(int[] values) {
        String[] names={"Дней","Целых\nдней","Уроков","Опоз-\nданий"};
        int[] fg={BLUE,RED,AMBER,MUTED};
        int[] bg={TINT,ROSE,HONEY,TILE};
        LinearLayout row=box(false);
        row.setGravity(Gravity.TOP);
        for(int i=0;i<4;i++) {
            LinearLayout t=box(true);
            t.setGravity(Gravity.CENTER_HORIZONTAL);
            paint(t,bg[i],16);
            pad(t,4,10);
            TextView n=label(""+values[i],22,fg[i],true);
            n.setTypeface(Typeface.DEFAULT_BOLD);
            t.addView(n,-2,-2);
            TextView c=label(names[i],11,dark?INK:0xff4b5160,false);
            c.setGravity(Gravity.CENTER);
            t.addView(c,-2,-2);
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-1,1);
            if(i>0) lp.setMarginStart(dp(6));
            row.addView(t,lp);
        }
        return row;
    }
    String reportGroup="";
    void analytics() {
        settings.removeAllViews();
        gap(settings,4);
        LinearLayout line=box(false);
        paint(line,CARD,18);
        if(!dark) line.setElevation(dp(1));
        pad(line,6,6);
        line.addView(button("‹",TILE,BLUE,()->{monthShown=monthShown.minusMonths(1);analytics();}));
        String name=monthShown.format(DateTimeFormatter.ofPattern("LLLL yyyy",ru));
        TextView title=title(name.substring(0,1).toUpperCase(ru)+name.substring(1),18);
        title.setGravity(Gravity.CENTER);grow(line,title);
        TextView next=button("›",TILE,BLUE,()->{monthShown=monthShown.plusMonths(1);analytics();});
        next.setEnabled(monthShown.isBefore(java.time.YearMonth.now()));next.setAlpha(next.isEnabled()?1f:.3f);line.addView(next);
        settings.addView(line);
        gap(settings,10);
        List<String> groups=new ArrayList<>();groups.add("Все классы");
        for(Pupil p:pupils)if(!groups.contains(p.group))groups.add(p.group);
        if(!groups.contains(reportGroup))reportGroup="";
        HorizontalScrollView strip=new HorizontalScrollView(this);
        strip.setHorizontalScrollBarEnabled(false);
        LinearLayout chips=box(false);
        for(int i=0;i<groups.size();i++) {
            String g=groups.get(i);
            boolean on=i==0?reportGroup.isEmpty():g.equals(reportGroup);
            TextView chip=button(g,on?INK:CARD,on?(dark?PAPER:WHITE):INK,()->{reportGroup=g.equals("Все классы")?"":g;analytics();});
            if(on&&dark){press(chip,PRIMARY,16);chip.setTextColor(WHITE);}
            if(!on&&!dark) chip.setElevation(dp(1));
            chip.setMinHeight(dp(42));
            chip.setTextSize(15);
            chip.setSelected(on);
            chips.addView(chip);
            gap(chips,8);
        }
        chips.setPadding(dp(2),dp(2),dp(2),dp(6));
        strip.addView(chips);
        settings.addView(strip);
        gap(settings,6);
        ArrayList<Book.Summary> data=new ArrayList<>();
        for(Pupil p:pupils) if(reportGroup.isEmpty()||reportGroup.equals(p.group)) data.add(summary(p,monthShown));
        data.sort(Comparator.comparingInt((Book.Summary s)->s.days).thenComparingInt(s->s.lessons).reversed());
        StringBuilder csv=new StringBuilder("\ufeffМесяц;Класс;Ученик;Даты с пропусками;Полные дни;Отдельные уроки;Опоздания\r\n");
        int[] totals=new int[4];
        for(Book.Summary s:data){totals[0]+=s.days;totals[1]+=s.full;totals[2]+=s.lessons;totals[3]+=s.late;}
        if(data.isEmpty()) {
            LinearLayout c=card();
            c.setGravity(Gravity.CENTER_HORIZONTAL);
            c.addView(art(R.drawable.books),-1,dp(110));
            TextView t=title("Добавьте учеников в журнал",18);
            t.setGravity(Gravity.CENTER);
            c.addView(t);
            settings.addView(c);
            return;
        }
        settings.addView(tiles(totals));
        gap(settings,10);
        TextView export=button("Сохранить отчёт CSV",CARD,BLUE,()->{
            report=csv.toString();
            try {startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                .setType("text/csv").putExtra(Intent.EXTRA_TITLE,"Attendance-"+monthShown+".csv"),82);}
            catch(RuntimeException e){toast("Нет приложения для сохранения файла");}
        });
        iconLeft(export,R.drawable.chart,BLUE);
        if(!dark) export.setElevation(dp(1));
        settings.addView(export);
        settings.addView(caption("Чаще всех пропускают"));
        LinearLayout box=card();
        pad(box,6,4);
        int max=Math.max(1,data.get(0).days);
        boolean first=true;
        for(Book.Summary s:data) {
            Pupil p=s.pupil;
            csv.append(monthShown+";"+p.group+";"+Book.csv(p.name)+";"+s.days+";"+s.full+";"+s.lessons+";"+s.late+"\r\n");
            if(!first) divider(box);
            first=false;
            LinearLayout row=box(false);
            pad(row,10,10);
            press(row,CARD,14);
            row.addView(avatar(p,40));
            gap(row,12);
            LinearLayout text=box(true);
            LinearLayout top=box(false);
            TextView who=label(p.name,16,INK,true);
            who.setSingleLine();
            who.setEllipsize(TextUtils.TruncateAt.END);
            grow(top,who);
            TextView badge=label(p.group,12,MUTED,true);
            paint(badge,TILE,8);
            pad(badge,7,2);
            top.addView(badge);
            text.addView(top);
            gap(text,3);
            text.addView(label(s.line(),13,MUTED,false));
            gap(text,6);
            LinearLayout bar=box(false);
            paint(bar,TILE,4);
            View fill=new View(this);
            paint(fill,s.days==0?TILE:s.full>0?RED:AMBER,4);
            bar.addView(fill,new LinearLayout.LayoutParams(0,dp(6),Math.max(s.days,0)));
            bar.addView(new Space(this),new LinearLayout.LayoutParams(0,dp(6),max-s.days));
            text.addView(bar,-1,dp(6));
            grow(row,text);
            row.setOnClickListener(v->profile(p));
            box.addView(row);
        }
        settings.addView(box);
        TextView help=label("Сначала ученики с наибольшим числом дней с пропусками. Целый день и отдельные уроки считаются раздельно. Нажмите на ученика для подробностей.",13,MUTED,false);
        help.setPadding(dp(4),dp(10),dp(4),dp(4));
        settings.addView(help);
    }
    // ---------- Резервная копия ----------
    void exportBackup() {
        try {startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
            .setType("application/json").putExtra(Intent.EXTRA_TITLE,"Uchitel-backup-"+LocalDate.now()+".json"),83);}
        catch(RuntimeException e){toast("Нет приложения для сохранения файла");}
    }
    void writeBackup(Uri uri) {
        try(java.io.OutputStream out=getContentResolver().openOutputStream(uri,"wt")) {
            JSONObject data=new JSONObject();
            for(Map.Entry<String,?> e:db.getAll().entrySet()) {
                Object v=e.getValue();
                if(e.getKey().equals("sim")||v==null) continue;
                String type=v instanceof Boolean?"b":v instanceof Integer?"i":v instanceof Long?"l":v instanceof Float?"f":"s";
                data.put(e.getKey(),new JSONArray().put(type).put(v instanceof Float?((Float)v).doubleValue():v));
            }
            JSONObject file=new JSONObject().put("app","tm.uchitel").put("version",1).put("saved",LocalDate.now().toString()).put("data",data);
            out.write(file.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));
            new Panel.Builder(this).icon(R.drawable.tick).setTitle("Копия сохранена")
                .setMessage("В файле имена учеников и телефоны родителей. Храните его в надёжном месте и не пересылайте посторонним.\n\nЧтобы восстановить: Настройки → «Восстановить из копии».")
                .setPositiveButton("Понятно",null).show();
        } catch(Exception e) {toast("Не удалось сохранить копию");}
    }
    // ---------- Служебный импорт классов ----------
    int serviceTaps;
    long lastServiceTap;
    void serviceTap() {
        long now=android.os.SystemClock.elapsedRealtime();
        serviceTaps=now-lastServiceTap>1500?1:serviceTaps+1;
        lastServiceTap=now;
        if(serviceTaps<7) return;
        serviceTaps=0;
        new Panel.Builder(this).icon(R.drawable.gear).setTitle("Для разработчика")
            .setItems(new String[]{"Вставить текст","Сканировать QR","Импорт классов из JSON","Сохранить пример файла"},(d,i)->{
                if(i==0) {pasteClasses();return;}
                if(i==1) {scanClasses();return;}
                try {
                    if(i==2) startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                        .setType("*/*").putExtra(Intent.EXTRA_MIME_TYPES,new String[]{"application/json","text/plain","application/octet-stream"}),85);
                    else startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                        .setType("application/json").putExtra(Intent.EXTRA_TITLE,"uchitel-class.json"),86);
                } catch(RuntimeException e) {toast("Нет приложения для работы с файлами");}
            }).setNegativeButton("Закрыть",null).show();
    }
    void writeSample(Uri uri) {
        try(java.io.OutputStream out=getContentResolver().openOutputStream(uri,"wt")) {
            out.write(ClassFile.sample().getBytes(java.nio.charset.StandardCharsets.UTF_8));
            toast("Пример сохранён");
        } catch(Exception e) {toast("Не удалось записать файл");}
    }
    void pasteClasses() {
        LinearLayout body=box(true);
        pad(body,18,6);
        TextView about=label("Первая строка — класс, ниже ученики: имя; телефон; второй телефон. Подойдёт и JSON, и таблица из Excel.",14,MUTED,false);
        about.setLineSpacing(dp(2),1);
        body.addView(about);
        gap(body,10);
        EditText text=field("7А\nАманов Батыр; 61000001; 62000001\nАтаева Огулджан; 61000002","",
            InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_MULTI_LINE|InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        text.setSingleLine(false);
        text.setMinLines(5);
        text.setMaxLines(9);
        text.setTextSize(15);
        text.setGravity(Gravity.TOP);
        body.addView(text);
        gap(body,10);
        body.addView(button("Вставить из буфера",TINT,BLUE,()->{
            ClipData clip=getSystemService(android.content.ClipboardManager.class).getPrimaryClip();
            CharSequence value=clip==null||clip.getItemCount()==0?null:clip.getItemAt(0).coerceToText(this);
            if(value==null||value.length()==0) {toast("Буфер пуст");return;}
            text.setText(value);
        }));
        ScrollView viewport=new ScrollView(this);
        viewport.addView(body);
        Panel panel=new Panel.Builder(this).icon(R.drawable.people).setTitle("Вставить список").setView(viewport)
            .setNegativeButton("Отмена",null).setPositiveButton("Проверить",null).show();
        // Окно с текстом остаётся открытым, пока список не импортирован: ошибку можно сразу поправить.
        panel.getButton(-1).setOnClickListener(v->{
            try {previewClasses(ClassFile.parse(text.getText().toString(),pupils),panel::dismiss);}
            catch(JSONException e) {classError("Текст не подошёл",e);}
        });
    }
    Scanner scanner;
    void scanClasses() {
        if(checkSelfPermission(Manifest.permission.CAMERA)!=PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.CAMERA},44);
            return;
        }
        openScanner();
    }
    void openScanner() {
        if(scanner!=null&&scanner.showing()) return;
        hideSnack();
        scanner=new Scanner(this,this::acceptQr);
        scanner.show(stage);
    }
    boolean acceptQr(String text) {
        ClassFile file;
        try {file=ClassFile.parse(text,pupils);}
        catch(JSONException e) {return false;}
        if(scanner!=null) scanner.close();
        previewClasses(file,()->{});
        return true;
    }
    void pickQr() {
        try {startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*"),87);}
        catch(RuntimeException e) {toast("Нет приложения для выбора картинки");}
    }
    void readQr(Uri uri) {
        String text=null;
        try {text=Scanner.decode(this,uri);} catch(Exception ignored) {}
        if(text==null) toast("QR на картинке не найден");
        else if(!acceptQr(text)) toast("В этом QR нет списка класса");
    }
    void classError(String title,Exception e) {
        new Panel.Builder(this).icon(R.drawable.gear).setTitle(title)
            .setMessage(e.getMessage()==null?"Не удалось прочитать список":e.getMessage()).setPositiveButton("Понятно",null).show();
    }
    void readClasses(Uri uri) {
        ClassFile file;
        try(java.io.InputStream in=getContentResolver().openInputStream(uri)) {
            java.io.ByteArrayOutputStream buffer=new java.io.ByteArrayOutputStream();
            byte[] chunk=new byte[8192];
            for(int n;(n=in.read(chunk))>0;) {
                buffer.write(chunk,0,n);
                if(buffer.size()>5_000_000) throw new java.io.IOException("Файл больше 5 МБ");
            }
            file=ClassFile.parse(buffer.toString("UTF-8"),pupils);
        } catch(Exception e) {classError("Файл не подошёл",e);return;}
        previewClasses(file,()->{});
    }
    void previewClasses(ClassFile file,Runnable done) {
        StringBuilder text=new StringBuilder("Новых учеников: "+file.added.size()+"\nОбновятся телефоны: "+file.updated.size()+
            "\nБез изменений: "+file.same);
        if(!file.groups.isEmpty()) text.append("\nКлассы: ").append(String.join(", ",file.groups));
        if(!file.problems.isEmpty()) {
            text.append("\n\nПропущено: ").append(file.problems.size());
            for(int i=0;i<Math.min(15,file.problems.size());i++) text.append("\n• ").append(file.problems.get(i));
            if(file.problems.size()>15) text.append("\n…");
        }
        Panel.Builder panel=new Panel.Builder(this).icon(R.drawable.people).setTitle("Импорт классов").setMessage(text.toString());
        if(file.changes()==0) {panel.setPositiveButton("Закрыть",null).show();return;}
        panel.setNegativeButton("Отмена",null).setPositiveButton("Импортировать",(d,i)->{
            before.clear();
            for(Pupil p:file.updated) pupils.removeIf(old->old.id.equals(p.id));
            pupils.addAll(file.updated);
            pupils.addAll(file.added);
            group=file.groups.iterator().next();
            done.run();
            save();
            navigate(1);
            snack("Добавлено: "+file.added.size()+", обновлено: "+file.updated.size(),null);
        }).show();
    }
    void importBackup() {
        try {startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
            .setType("*/*").putExtra(Intent.EXTRA_MIME_TYPES,new String[]{"application/json","text/plain","application/octet-stream"}),84);}
        catch(RuntimeException e){toast("Нет приложения для выбора файла");}
    }
    void readBackup(Uri uri) {
        JSONObject data;
        int count;
        try(java.io.InputStream in=getContentResolver().openInputStream(uri)) {
            java.io.ByteArrayOutputStream buffer=new java.io.ByteArrayOutputStream();
            byte[] chunk=new byte[8192];
            for(int n;(n=in.read(chunk))>0;) {
                buffer.write(chunk,0,n);
                if(buffer.size()>20_000_000) throw new java.io.IOException("too big");
            }
            JSONObject file=new JSONObject(buffer.toString("UTF-8"));
            if(!"tm.uchitel".equals(file.optString("app"))) throw new JSONException("not ours");
            data=file.getJSONObject("data");
            JSONArray list=data.optJSONArray("pupils");
            count=list==null?0:new JSONArray(list.getString(1)).length();
        } catch(Exception e) {toast("Это не копия журнала «Учитель онлайн»");return;}
        new Panel.Builder(this).icon(R.drawable.history).setTitle("Восстановить журнал?")
            .setMessage("В копии учеников: "+count+".\n\nТекущий журнал на этом телефоне будет заменён данными из копии.")
            .setNegativeButton("Отмена",null).setPositiveButton("Восстановить",(d,i)->{
                SharedPreferences.Editor edit=db.edit().clear();
                try {
                    for(Iterator<String> keys=data.keys();keys.hasNext();) {
                        String key=keys.next();
                        JSONArray v=data.getJSONArray(key);
                        switch(v.getString(0)) {
                            case "b" -> edit.putBoolean(key,v.getBoolean(1));
                            case "i" -> edit.putInt(key,v.getInt(1));
                            case "l" -> edit.putLong(key,v.getLong(1));
                            case "f" -> edit.putFloat(key,(float)v.getDouble(1));
                            default -> edit.putString(key,v.getString(1));
                        }
                    }
                    edit.putBoolean(Tour.SEEN,true);
                } catch(JSONException e) {toast("Копия повреждена");return;}
                if(!edit.commit()) {toast("Не удалось восстановить");return;}
                toast("Журнал восстановлен");
                recreate();
            }).show();
    }
    void saveReport(Uri uri) {
        if(uri==null||report==null){toast("Повторите сохранение");return;}
        try(java.io.OutputStream out=getContentResolver().openOutputStream(uri,"wt")) {
            out.write(report.getBytes(java.nio.charset.StandardCharsets.UTF_8));toast("Отчёт сохранён");
        } catch(Exception e) {toast("Не удалось записать файл");}
        report=null;
    }

    // ---------- Отметки ----------
    final Map<String,Boolean> before=new LinkedHashMap<>();
    TextView undo;
    LinearLayout shortcuts;
    void change(SharedPreferences.Editor edit,String key,boolean value) {
        before.putIfAbsent(key,db.getBoolean(key,false));
        if(value) edit.putBoolean(key,true); else edit.remove(key);
    }
    void undoChange() {
        if(before.isEmpty()) return;
        SharedPreferences.Editor edit=db.edit();
        before.forEach((key,value)->{if(value)edit.putBoolean(key,true);else edit.remove(key);});
        before.clear();
        edit.apply();
        render();
        snack("Отметки восстановлены",null);
    }
    boolean late(Pupil p) {return db.getBoolean("late/"+p.event(day,shift,lesson),false);}
    // mode: 0 — здесь, 1 — нет в школе, 2 — нет на уроке, 3 — опоздал, 4 — пришёл с урока from, 5 — снять все отметки смены
    void changeMark(SharedPreferences.Editor edit,Pupil p,int mode,int from) {
        String full="away/"+p.event(day,shift,0);
        boolean whole=db.getBoolean(full,false);
        change(edit,full,mode==1);
        for(int n=1;n<=6;n++) {
            String id=p.event(day,shift,n);
            if(mode==1 || mode==4 || mode==5) {
                change(edit,"away/"+id, mode==4 && n<from);
                change(edit,"late/"+id,mode==4 && n==from);
            } else if(n==lesson) {
                change(edit,"away/"+id,mode==2);
                change(edit,"late/"+id,mode==3);
            } else if(whole) change(edit,"away/"+id,true);
        }
    }
    boolean mark(Pupil p,int mode,int from) {
        if(syncLesson()||!Daily.schoolDay(day)) {render();toast("Проверьте выбранный урок");return false;}
        before.clear();
        SharedPreferences.Editor edit=db.edit();
        changeMark(edit,p,mode,from);
        edit.apply();
        list.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY);
        render();
        String[] done={"здесь","нет в школе","нет на уроке "+lesson,"опоздал на урок "+lesson,"пришёл с "+from+"-го урока","отметки сняты"};
        snack(shortName(p)+" — "+done[mode],this::undoChange);
        return true;
    }
    String shortName(Pupil p) {
        String[] parts=p.name.split(" ");
        return parts.length>1?parts[0]+" "+parts[1].substring(0,parts[1].offsetByCodePoints(0,1))+".":p.name;
    }
    /** Одно нажатие на статус: «Здесь» ⇄ «Нет в школе». */
    void quick(Pupil p) {
        if(reason(p)==0) {
            if(lesson>1) mark(p,4,lesson);
            else mark(p,5,0);
        } else if(absent(p)||late(p)) mark(p,0,0);
        else mark(p,1,0);
    }
    void allPresent() {
        if(!Daily.schoolDay(day)||syncLesson()){render();return;}
        String scope=day+"/"+shift+"/"+lesson+"/"+group;
        new Panel.Builder(this).icon(R.drawable.tick).setTitle("Все присутствуют?")
          .setMessage(group+" · урок "+lesson+". Снять пропуски на этом уроке у всего класса? Отметки об опоздании сохранятся.")
          .setPositiveButton("Да, все на месте",(d,i)->{
              if(syncLesson()||!scope.equals(day+"/"+shift+"/"+lesson+"/"+group)){render();return;}
              before.clear();
              SharedPreferences.Editor edit=db.edit();
              for(Pupil p:pupils) if(p.group.equals(group)&&absent(p)) changeMark(edit,p,0,0);
              edit.apply(); render();
              snack("Все присутствуют",before.isEmpty()?null:this::undoChange);
          }).setNegativeButton("Отмена",null).show();
    }
    void markAttendance(Pupil p) {
        String[] choices={"Здесь","Нет в школе • вся смена","Нет на уроке № "+lesson,"Опоздал на этот урок","Пришёл с урока…","Снять все отметки за смену","Карточка ученика"};
        int current=reason(p)==0?1:absent(p)?2:late(p)?3:0;
        sheet=new Panel.Builder(this).icon(R.drawable.attendance).setTitle(p.name+" · "+group)
            .setSingleChoiceItems(choices,current,(d,i)->{
                if(i==6){profile(p);return;}
                if(i==5){mark(p,5,0);return;}
                if(i==4) {
                    String[] starts=new String[6];
                    for(int n=1;n<=6;n++) starts[n-1]="С "+n+"-го урока";
                    sheet=new Panel.Builder(this).icon(R.drawable.calendar).setTitle("С какого урока пришёл?")
                        .setItems(starts,(dlg,n)->mark(p,4,n+1)).setNegativeButton("Отмена",null).show();
                } else mark(p,i,0);
            }).setNegativeButton("Отмена",null).show();
    }

    // ---------- Всплывающая полоса с «Отменить» ----------
    LinearLayout snackBar;
    TextView snackText, snackAction;
    final Runnable hide=this::hideSnack;
    void snack(String text,Runnable action) {
        if(stage==null) {toast(text);return;}
        if(snackBar==null) {
            snackBar=box(false);
            paint(snackBar,dark?0xffe8ecf4:0xff1e2430,16);
            snackBar.setElevation(dp(8));
            snackBar.setPadding(dp(16),dp(4),dp(6),dp(4));
            snackBar.setMinimumHeight(dp(52));
            snackText=label("",15,dark?0xff141821:WHITE,false);
            snackText.setMaxLines(2);
            grow(snackBar,snackText);
            snackAction=label("Отменить",15,dark?0xff2457c5:0xff8fb8ff,true);
            snackAction.setGravity(Gravity.CENTER);
            snackAction.setMinHeight(dp(44));
            snackAction.setPadding(dp(14),0,dp(14),0);
            snackBar.addView(snackAction);
            FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM);
            lp.setMargins(dp(12),0,dp(12),0);
            stage.addView(snackBar,lp);
        }
        snackText.setText(text);
        snackAction.setVisibility(action==null?View.GONE:View.VISIBLE);
        snackAction.setOnClickListener(v->{hideSnack();if(action!=null)action.run();});
        FrameLayout.LayoutParams lp=(FrameLayout.LayoutParams)snackBar.getLayoutParams();
        int lift=nav.getHeight()+(send.getVisibility()==View.VISIBLE?dp(66):0)+dp(10);
        lp.bottomMargin=lift;
        snackBar.setLayoutParams(lp);
        snackBar.removeCallbacks(hide);
        if(snackBar.getVisibility()!=View.VISIBLE||snackBar.getAlpha()<1) {
            snackBar.setVisibility(View.VISIBLE);
            snackBar.setAlpha(0f);
            snackBar.setTranslationY(dp(16));
            snackBar.animate().alpha(1).translationY(0).setDuration(180).start();
        }
        snackBar.announceForAccessibility(text);
        snackBar.postDelayed(hide,action==null?2500:5000);
    }
    void hideSnack() {
        if(snackBar==null||snackBar.getVisibility()!=View.VISIBLE) return;
        snackBar.removeCallbacks(hide);
        snackBar.animate().alpha(0).translationY(dp(16)).setDuration(160)
            .withEndAction(()->snackBar.setVisibility(View.GONE)).start();
    }

    // ---------- Телефоны и SMS ----------
    void phoneLine(LinearLayout body,EditText field) {
        LinearLayout row=box(false);
        grow(row,field);
        gap(row,8);
        TextView pick=button("Контакты",TINT,BLUE,()->{
            contactField=field;
            Intent intent=new Intent(Intent.ACTION_PICK,android.provider.ContactsContract.CommonDataKinds.Phone.CONTENT_URI);
            try{startActivityForResult(intent,81);}
            catch(RuntimeException e){toast("Контакты недоступны. Введите номер вручную.");}
        });
        pad(pick,10,6);
        pick.setTextSize(14);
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
                case "sent" -> "✓ SMS отправлено";
                case "failed" -> "⚠ "+db.getString("error/"+key,"Ошибка SMS");
                case "partial" -> "⚠ Часть SMS не ушла";
                case "pending" -> "… Ожидаем ответ";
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
        if(!day.equals(LocalDate.now())&&page==0) {day=LocalDate.now();automatic=true;syncLesson();reset();return;}
        if(syncLesson()) {render();toast("Урок сменился. Проверьте список.");return;}
        List<Book.Packet> batch=packets(retry,all);
        if(batch.isEmpty()){toast(retry?"Нет неудачных отправок":"Нет новых сообщений");return;}
        LinearLayout body=box(true);
        pad(body,18,8);
        simChoice=button(simLabel()+"  ▾",TILE,BLUE,this::chooseSim);
        iconLeft(simChoice,R.drawable.mail,BLUE);
        body.addView(simChoice);
        gap(body,10);
        TextView about=label((all?"Все классы":"Класс "+group)+" · "+shift+"-я смена · урок "+lesson+
            ". На один номер уходит одно общее сообщение.",14,MUTED,false);
        about.setLineSpacing(dp(2),1);
        body.addView(about);
        if(!retry&&packets(true,all).size()>0) {
            gap(body,8);
            body.addView(button("Только неудачные",ROSE,RED,()->{preview.dismiss();review(true,all);}));
        }
        if(!retry && (all||packets(false,true).stream().mapToInt(b->b.lines.size()).sum()>
            batch.stream().mapToInt(b->b.lines.size()).sum())) {
            gap(body,8);
            body.addView(button(all?"Только "+group:"Включить другие классы",TINT,BLUE,()->{preview.dismiss();review(false,!all);}));
        }
        ArrayList<CheckBox> chosen=new ArrayList<>();
        for(Book.Packet item:batch) {
            gap(body,12);
            LinearLayout message=box(true);
            paint(message,TILE,18);
            pad(message,12,8);
            CheckBox check=new CheckBox(this);
            check.setText(contacts.full(item.phone)+(item.failed?" · повтор":""));
            check.setTextSize(15);
            check.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
            check.setTextColor(item.failed?RED:INK);
            check.setButtonTintList(ColorStateList.valueOf(BLUE));
            check.setMinHeight(dp(44));
            check.setChecked(true);
            chosen.add(check); message.addView(check);
            TextView bubble=label(item.text(),15,INK,false);
            bubble.setLineSpacing(dp(2),1);
            paint(bubble,CARD,14);pad(bubble,12,10);message.addView(bubble);
            gap(message,4);
            body.addView(message);
        }
        gap(body,12);
        TextView warn=label("Проверьте номера и имена. Оператор может брать плату за каждую часть SMS.",14,RED,true);
        paint(warn,ROSE,14);
        pad(warn,12,10);
        body.addView(warn);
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
            int sent=0;
            for(int i=0;i<batch.size();i++) if(chosen.get(i).isChecked()) {dispatch(manager,batch.get(i));sent++;}
            render();
            snack("Отправляем SMS: "+sent+". Статус появится у учеников.",null);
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

    // ---------- Отрисовка списка ----------
    void render() {
        list.removeAllViews();

        int total=0, away=0;
        LocalDate today=LocalDate.now();
        boolean overview=daily();
        historyMode.setText(overview?"Все классы  ·  открыть по урокам  ›":"‹  Все отсутствующие за день");
        tabStrip.setVisibility(page>=3||overview||pupils.isEmpty()||(page==0&&searchOpen)?View.GONE:View.VISIBLE);
        boolean blank=pupils.isEmpty(), today0=page==0&&!blank, finding=today0&&searchOpen, workday=Daily.schoolDay(day);
        lessonCard.setVisibility((today0&&!finding)||(page==2&&!overview)?View.VISIBLE:View.GONE);
        add.setVisibility(page<2&&!blank?View.VISIBLE:View.GONE);
        lens.setVisibility(today0?View.VISIBLE:View.GONE);
        lens.setColorFilter(searchOpen?WHITE:BLUE);
        press(lens,searchOpen?PRIMARY:CARD,16);
        lens.setContentDescription(searchOpen?"Закрыть поиск":"Найти ученика");
        tools.setVisibility(page==2||(page==1&&!blank)||finding?View.VISIBLE:View.GONE);
        undo.setVisibility(today0&&!before.isEmpty()?View.VISIBLE:View.GONE);
        roll.setVisibility(today0?View.VISIBLE:View.GONE);
        everyone.setVisibility(roll.getVisibility());
        send.setVisibility(View.GONE);
        if(page==2) {
            date.setText(day.format(DateTimeFormatter.ofPattern("d MMM",ru)));
            drawWeek(today);
        }
        shortcuts.setVisibility((today0&&!finding&&workday)||(page==2&&!overview)?View.VISIBLE:View.GONE);
        tip.setVisibility(!finding&&page==0&&!pupils.isEmpty()&&Daily.schoolDay(day)&&!db.getBoolean("tipSeen",false)?View.VISIBLE:View.GONE);
        // Предложение показываем один раз и не вместе с подсказкой об отметках.
        contactTip.setVisibility(today0&&!finding&&workday&&db.getBoolean("tipSeen",false)
            &&!db.getBoolean("contactsAsked",false)&&!contacts.allowed()?View.VISIBLE:View.GONE);
        if(overview) {renderDay();return;}
        if(page>=3)return;
        updateSchedule();
        boolean schoolDay=Daily.schoolDay(day);
        LinearLayout group=null;
        int shown=0;
        boolean avatars=!big||page==1||getResources().getConfiguration().screenWidthDp>=400;
        for(Pupil p:pupils) {
            if(!p.group.equals(this.group)) continue;
            total++;
            boolean missing=absent(p);
            if(missing) away++;
            String status=state(p);

            if((onlyAbsent&&!missing)||!p.name.toLowerCase(ru).contains(query)) continue;
            if(group==null) {
                group=card();
                pad(group,6,4);
                list.addView(group);
            } else {
                divider(group);
                if(!avatars) ((LinearLayout.LayoutParams)group.getChildAt(group.getChildCount()-1).getLayoutParams()).setMarginStart(dp(8));
            }
            shown++;
            LinearLayout row=box(false);
            row.setPadding(dp(8),dp(8),dp(4),dp(8));
            row.setMinimumHeight(dp(64));
            // На узком экране с крупным текстом имя важнее аватара.
            if(avatars) {
                TextView badge=avatar(p,40);
                badge.setOnClickListener(v->form(p));
                badge.setContentDescription("Изменить данные: "+p.name);
                row.addView(badge);
                gap(row,10);
            }
            LinearLayout middle=box(true);
            TextView who=label(p.name,16,INK,true);
            who.setMaxLines(2);
            who.setEllipsize(TextUtils.TruncateAt.END);
            middle.addView(who);
            String info=missing?statusText(p):"";
            boolean problem=status.equals("failed")||status.equals("partial");
            if(page==1) {
                List<String> lines=new ArrayList<>();
                for(String n:p.numbers()) lines.add(contacts.name(n).isEmpty()?n:contacts.name(n));
                info=String.join("\n",lines);
            }
            else if(info.isEmpty()) info=missing?"SMS ещё не отправлено":late(p)?"Опоздал на урок "+lesson:"";
            if(!info.isEmpty()) gap(middle,2);
            if(!info.isEmpty()) middle.addView(label(info,13,problem?RED:status.equals("sent")&&page!=1?GREEN:MUTED,problem));
            middle.setOnClickListener(v->profile(p));
            middle.setMinimumHeight(dp(44));
            middle.setGravity(Gravity.CENTER_VERTICAL);
            grow(row,middle);
            gap(row,8);
            if(page==1) {
                row.addView(iconButton(R.drawable.phone,"Позвонить родителям: "+p.name,MINT,GREEN,()->call(p)),dp(44),dp(44));
                gap(row,6);
                row.addView(iconButton(R.drawable.edit,"Править: "+p.name,TINT,BLUE,()->form(p)),dp(44),dp(44));
                gap(row,4);
                press(row,CARD,14);
                row.setOnClickListener(v->form(p));
            } else {
                boolean school=reason(p)==0, isLate=late(p);
                String title=!schoolDay?"Выходной":isLate&&!missing?"Опоздал":!missing?"Здесь":school?"Нет в школе":"Нет на уроке";
                int bg=!missing?(isLate?TINT:MINT):school?ROSE:HONEY;
                int fg=!missing?(isLate?BLUE:GREEN):school?RED:AMBER;
                TextView mark=button(title,bg,fg,()->quick(p));
                mark.setTextSize(14);
                mark.setMinWidth(dp(88));
                single(mark,44);
                pad(mark,10,4);
                mark.setEnabled(schoolDay);
                mark.setContentDescription(p.name+": "+title+". Нажмите, чтобы "+(missing||isLate?"отметить «Здесь»":"отметить «Нет в школе»")+". Удерживайте для других отметок");
                mark.setOnLongClickListener(v->{markAttendance(p);return true;});
                row.addView(mark);
                ImageView more=iconButton(R.drawable.more,"Другие отметки: "+p.name,Color.TRANSPARENT,MUTED,()->markAttendance(p));
                more.setEnabled(schoolDay);
                more.setAlpha(schoolDay?1f:.35f);
                row.addView(more,dp(36),dp(48));
                if(missing) {
                    GradientDrawable stripe=new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,new int[]{school?(dark?0x30ff9e9e:0x14c2362c):(dark?0x30ffcf7a:0x14c98a00),Color.TRANSPARENT});
                    stripe.setCornerRadius(dp(14));
                    row.setBackground(stripe);
                }
            }
            group.addView(row);
            if(page==0&&missing) {
                LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);
                lp.setMargins(dp(avatars?58:8),0,dp(8),dp(10));
                group.addView(callChip(p),lp);
            }
        }
        String noun=total%10==1&&total%100!=11?"ученик":total%10>=2&&total%10<=4&&(total%100<12||total%100>14)?"ученика":"учеников";
        classLine.setText(this.group.isEmpty()?"Нет классов":this.group+" · "+(total-away)+" из "+total);
        classLine.setContentDescription(this.group+" класс, на месте "+(total-away)+" из "+total);
        ring.update(total-away,total);
        paint(absentFilter,onlyAbsent?ROSE:CARD,16);
        if(!onlyAbsent&&!dark) absentFilter.setElevation(dp(1)); else absentFilter.setElevation(0);
        absentFilter.setText(onlyAbsent?"✓ Нет · "+away:"Нет · "+away);
        absentFilter.setContentDescription(onlyAbsent?"Показать всех":"Показать только отсутствующих");
        absentFilter.setTextColor(onlyAbsent?RED:INK);
        if(shown==0) {
            if(pupils.isEmpty()) empty(R.drawable.books,"Начните со списка класса",
                "Впишите имя, класс и телефон родителя. Кнопка «Ещё» сразу откроет следующего ученика.");
            else empty(R.drawable.books,query.isEmpty()&&onlyAbsent?"Все на месте":"Никого не нашли",
                query.isEmpty()&&onlyAbsent?"В этом классе сегодня нет отсутствующих.":total+" "+noun+" в классе. Проверьте написание имени.");
        }
        if(blank&&page<2) {
            TextView start=button("Добавить учеников",PRIMARY,WHITE,()->form(null));
            start.setTextSize(17);
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(56));
            lp.topMargin=dp(12);
            list.addView(start,lp);
        }
        // Кнопка внизу появляется, только когда есть что сделать.
        if(!today0||finding||!schoolDay) return;
        int recipients=packets(false,false).size();
        boolean past=!day.equals(today);
        send.setText(past?"Вернуться к сегодняшнему дню":"Проверить SMS  ·  "+recipients);
        send.setVisibility(past||recipients>0?View.VISIBLE:View.GONE);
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
        contacts.load(this::contactsChanged);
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
        grade.setGravity(Gravity.CENTER);
        letter.setGravity(Gravity.CENTER);

        body.addView(label("Ученик",14,MUTED,true));
        gap(body,6);body.addView(name);
        gap(body,14);
        LinearLayout labels=box(false);
        grow(labels,label("Класс",14,MUTED,true));
        gap(labels,10);
        grow(labels,label("Буква",14,MUTED,true));
        body.addView(labels);
        LinearLayout pair=box(false);
        grow(pair,grade);
        gap(pair,10);
        grow(pair,letter);
        gap(body,6);body.addView(pair);
        gap(body,14);
        body.addView(label("Телефон родителя",14,MUTED,true));
        gap(body,6);phoneLine(body,phone);
        gap(body,12);
        body.addView(label("Второй родитель · по желанию",14,MUTED,true));
        gap(body,6);phoneLine(body,second);
        gap(body,10);
        if(old==null) body.addView(label("«Ещё» сохранит ученика и оставит класс для следующего.",13,MUTED,false));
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
            } else {dialog.dismiss();snack((old==null?"Добавлен: ":"Сохранено: ")+p.name+" · "+p.group,null);}
            };
            if(overlaps.isEmpty()) commit.run();
            else new Panel.Builder(this).icon(R.drawable.people).setTitle("Общий номер родителя?")
                .setMessage("Этот номер уже указан у следующих учеников:\n"+String.join("\n",overlaps)+"\nЕсли это одна семья, их SMS будут объединены при общей отправке.")
                .setPositiveButton("Одна семья",(dlg,i)->commit.run()).setNegativeButton("Исправить",null).show();
        };
        dialog.getButton(-1).setOnClickListener(submit);
        if(old==null) dialog.getButton(-3).setOnClickListener(submit);
        else dialog.getButton(-3).setOnClickListener(v->new Panel.Builder(this)
            .setTitle("Удалить из журнала?").setMessage(old.name+" • "+old.group+"\nТакже удалятся отметки за все даты. Это нельзя отменить.")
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
        if(code==45) {
            if(contacts.allowed()) contacts.load(this::contactsChanged);
            else if(!shouldShowRequestPermissionRationale(Manifest.permission.READ_CONTACTS))
                new Panel.Builder(this).icon(R.drawable.people).setTitle("Нет доступа к контактам")
                    .setMessage("Журнал работает и без него, звонить тоже можно. Чтобы видеть имена родителей, разрешите «Контакты» в настройках приложения.")
                    .setNegativeButton("Закрыть",null).setPositiveButton("Открыть настройки",(d,i)->{
                        try {startActivity(new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.fromParts("package",getPackageName(),null)));}
                        catch(RuntimeException e) {toast("Откройте настройки телефона вручную");}
                    }).show();
            contactsChanged();
        }
        if(code==44) {
            openScanner();
            if(checkSelfPermission(Manifest.permission.CAMERA)!=PackageManager.PERMISSION_GRANTED) scanner.hint.setText("Нет доступа к камере. Выберите картинку с QR.");
        }
        if(code==43) {
            if(results.length>0&&results[0]==PackageManager.PERMISSION_GRANTED) showCards();
            else {
                db.edit().putInt("sim",-1).apply();
                if(page==4&&subPage) smsSettings();
                if(preview!=null&&preview.isShowing()) simChoice.setText(simLabel()+"  ▾");
                toast("Без доступа к SIM используется карта Android по умолчанию.");
            }
        }
        if(code==42) toast(results.length>0&&results[0]==PackageManager.PERMISSION_GRANTED
            ?"Разрешение получено. Нажмите «Отправить» ещё раз."
            :"SMS не отправлены. Разрешите отправку SMS в настройках приложения.");
    }
}
