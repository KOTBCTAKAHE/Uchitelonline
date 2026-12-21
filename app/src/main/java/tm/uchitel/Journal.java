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
    static final int PAPER=0xfff9f6ee, INK=0xff113f3b, GREEN=0xff115c50, MINT=0xffd9f4e7,
        MUTED=0xff516a64, WHITE=Color.WHITE, RED=0xffa23624, ROSE=0xffffe5db;
    final Locale ru = new Locale("ru");
    final ArrayList<Pupil> pupils = new ArrayList<>();
    final ArrayList<Pupil> queue = new ArrayList<>();
    SharedPreferences db;
    LocalDate day = LocalDate.now();
    String group = "", query = "";
    boolean onlyAbsent;
    LinearLayout list;
    TextView date, summary, lessonButton, absentFilter, send;
    HorizontalScrollView tabStrip;
    LinearLayout tabs;
    EditText search;
    int lesson=1;
    ScrollView scroll;
    AlertDialog preview;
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
        paint(e,PAPER,12);
        pad(e,12,9);
        return e;
    }
    void toast(String message) { Toast.makeText(this,message,Toast.LENGTH_LONG).show(); }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        getWindow().setStatusBarColor(PAPER);
        getWindow().setNavigationBarColor(PAPER);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR |
            View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        db = getSharedPreferences("journal",0);
        group = db.getString("group","");
        if(state!=null) {
            day=LocalDate.parse(state.getString("day",day.toString()));
            onlyAbsent=state.getBoolean("absent");
            lesson=state.getInt("lesson",1);
        }
        try {
            JSONArray data = new JSONArray(db.getString("pupils","[]"));
            for(int i=0;i<data.length();i++) {
                JSONArray p=data.getJSONArray(i);
                pupils.add(new Pupil(p.getString(0),p.getString(1),p.getString(2),p.getString(3)));
            }
        } catch(JSONException error) {
            toast("Не удалось прочитать журнал");
            finish();
            return;
        }
        LinearLayout root=box(true);
        root.setBackgroundColor(PAPER);
        pad(root,16,10);
        LinearLayout header=box(false);
        grow(header,label("Мой журнал",25,INK,true));
        header.addView(button("＋ Ученик",GREEN,WHITE,()->form(null)));
        root.addView(header);
        gap(root,12);
        tabStrip=new HorizontalScrollView(this);
        tabStrip.setHorizontalScrollBarEnabled(false);
        tabs=box(false);
        tabStrip.addView(tabs);
        root.addView(tabStrip);
        LinearLayout card=box(false);
        paint(card,INK,22);
        pad(card,10,6);
        LinearLayout details=box(true);
        date=button("",INK,WHITE,this::pickDay);
        date.setTextSize(17);
        date.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
        details.addView(date);
        summary=label("",15,MINT,true);
        pad(summary,12,4);
        details.addView(summary);
        gap(details,6);
        grow(card,details);
        ImageView school=art(R.drawable.school);
        int size=dp(getResources().getConfiguration().screenWidthDp<360?82:108);
        card.addView(school,size,size);
        root.addView(card);
        if(getResources().getConfiguration().screenHeightDp<490) {
            school.setVisibility(View.GONE);
            summary.setVisibility(View.GONE);
            header.setVisibility(View.GONE);
            card.addView(button("＋ Ученик",MINT,INK,()->form(null)));
        }
        gap(root,10);
        LinearLayout tools=box(false);
        search=field("Поиск","",InputType.TYPE_CLASS_TEXT);
        paint(search,WHITE,15);
        grow(tools,search);
        gap(tools,8);
        lessonButton=button("",0xffffe7b9,INK,this::pickLesson);
        tools.addView(lessonButton);
        gap(tools,6);
        absentFilter=button("Нет в классе",WHITE,INK,()->{onlyAbsent=!onlyAbsent;reset();});
        tools.addView(absentFilter);
        root.addView(tools);
        gap(root,8);
        list=box(true);
        scroll=new ScrollView(this);
        scroll.addView(list);
        root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        gap(root,8);
        send=button("",GREEN,WHITE,this::review);
        root.addView(send,-1,dp(56));
        setContentView(root);
        rebuildTabs();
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
        out.putInt("lesson",lesson);
    }
    @Override protected void onResume() {
        super.onResume();
        if(list!=null) {
            db.registerOnSharedPreferenceChangeListener(listener);
            render();
        }
    }
    @Override protected void onPause() {
        if(db!=null) db.unregisterOnSharedPreferenceChangeListener(listener);
        super.onPause();
    }
    void reset() { scroll.scrollTo(0,0);render(); }
    void pickDay() {
        DatePickerDialog d=new DatePickerDialog(this,(v,y,m,n)->{
            day=LocalDate.of(y,m+1,n); reset();
        },day.getYear(),day.getMonthValue()-1,day.getDayOfMonth());
        d.getDatePicker().setMaxDate(System.currentTimeMillis());
        d.setButton(DialogInterface.BUTTON_NEUTRAL,"Сегодня",(dialog,i)->{day=LocalDate.now();reset();});
        d.show();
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
        tabs.setPadding(0,0,0,dp(10));
        for(String g:groups) {
            boolean active=g.equals(group);
            TextView t=button(g,active?GREEN:WHITE,active?WHITE:INK,()->{
                group=g;
                onlyAbsent=false;
                search.setText("");
                rebuildTabs();
                reset();
            });
            t.setSelected(active);
            t.setMinWidth(dp(68));
            t.setTextSize(17);
            tabs.addView(t);
            gap(tabs,7);
            if(active) tabStrip.post(()->tabStrip.smoothScrollTo(t.getLeft()-(tabStrip.getWidth()-t.getWidth())/2,0));
        }
    }
    void pickLesson() {
        String[] choices=new String[12];
        for(int i=0;i<choices.length;i++) choices[i]="Урок "+(i+1);
        new AlertDialog.Builder(this).setTitle("Номер урока")
            .setSingleChoiceItems(choices,lesson-1,(d,i)->{lesson=i+1;d.dismiss();reset();}).show();
    }
    int reason(Pupil p) {
        if(db.getBoolean("away/"+p.key(day),false)) return 0;
        return db.getBoolean("away/"+p.event(day,lesson),false)?lesson:-1;
    }
    void markAttendance(Pupil p) {
        int current=reason(p);
        String[] choices={"Здесь","Нет в школе • весь день","Нет на уроке № "+lesson};
        new AlertDialog.Builder(this).setTitle(p.name+" · "+group)
            .setSingleChoiceItems(choices,current<0?0:current==0?1:2,(d,i)->{
                d.dismiss();
                SharedPreferences.Editor edit=db.edit();
                edit.putBoolean("away/"+p.key(day),i==1);
                if(i==1) {
                    for(int n=1;n<=12;n++) edit.remove("away/"+p.event(day,n));
                } else edit.putBoolean("away/"+p.event(day,lesson),i==2);
                edit.apply();
                render();
            }).setNegativeButton("Отмена",null).show();
    }
    String state(Pupil p) { return reason(p)<0?"":db.getString("sms/"+p.event(day,reason(p)),""); }
    boolean absent(Pupil p) { return reason(p)>=0; }
    void render() {
        list.removeAllViews();
        queue.clear();
        int total=0, away=0;
        LocalDate today=LocalDate.now();
        date.setText(day.format(DateTimeFormatter.ofPattern(day.equals(today)?"'Сегодня,' d MMM":"d MMM yyyy",ru))+" ▾");
        lessonButton.setText("Урок "+lesson+" ▾");
        paint(absentFilter,onlyAbsent?ROSE:WHITE,15);
        absentFilter.setText(onlyAbsent?"✓ Нет":"Нет");
        absentFilter.setTextColor(onlyAbsent?RED:INK);
        for(Pupil p:pupils) {
            if(!p.group.equals(group)) continue;
            total++;
            boolean missing=absent(p);
            if(missing) away++;
            String status=state(p);
            if(p.eligible(day,today,missing,status)) queue.add(p);
            if((onlyAbsent&&!missing)||!p.name.toLowerCase(ru).contains(query)) continue;
            LinearLayout row=box(false);
            paint(row,WHITE,17);
            pad(row,10,9);
            TextView badge=button(p.name.substring(0,p.name.offsetByCodePoints(0,1)).toUpperCase(ru),
                total%2==0?0xffffefd3:0xffe6f0ee,INK,()->form(p));
            badge.setTextSize(19);
            badge.setContentDescription("Изменить данные: "+p.name);
            row.addView(badge);
            gap(row,10);
            LinearLayout middle=box(true);
            middle.addView(label(p.name,17,INK,true));
            String info=switch(status) {
                case "sent" -> "SMS отправлено";
                case "pending" -> "SMS • ждём результат";
                case "partial" -> "Ушла часть SMS";
                case "failed" -> "Ошибка отправки";
                default -> "Изменить данные";
            };
            middle.addView(label(info,13,status.equals("failed")||status.equals("partial")?RED:MUTED,false));
            middle.setOnClickListener(v->form(p));
            grow(row,middle);
            gap(row,6);
            boolean school=reason(p)==0;
            String title=!missing?"Здесь":school?"Нет в школе":"Нет на уроке";
            TextView mark=button(title,!missing?MINT:school?ROSE:0xffffedc5,
                !missing?GREEN:school?RED:0xff80500d,()->markAttendance(p));
            mark.setTextSize(14);
            pad(mark,9,6);
            mark.setContentDescription(p.name+", "+title+". Изменить отметку");
            row.addView(mark);
            list.addView(row);
            gap(list,8);
        }
        summary.setText(total==0?"Ваш классный журнал":group+"   ·   Всего "+total+"\nЗдесь "+(total-away)+"    Нет "+away);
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
        boolean active=!queue.isEmpty();
        send.setText(!day.equals(today)?"Архив • выбрать сегодня":active?"Проверить SMS  ·  "+queue.size():away==0?"Отметьте отсутствующих":"Новых SMS нет");
        send.setEnabled(active||!day.equals(today));
        send.setAlpha(send.isEnabled()?1f:0.55f);
    }

    void save() {
        Collator order=Collator.getInstance(ru);
        pupils.sort(Comparator.comparingInt((Pupil p)->p.group.length())
            .thenComparing(p->p.group,order).thenComparing(p->p.name,order));
        JSONArray data=new JSONArray();
        boolean found=false;
        for(Pupil p:pupils) {
            data.put(new JSONArray().put(p.id).put(p.name).put(p.group).put(p.phone));
            if(p.group.equals(group)) found=true;
        }
        if(!found) group="";
        rebuildTabs();
        db.edit().putString("pupils",data.toString()).putString("group",group).apply();
        render();
    }

    void form(Pupil old) {
        LinearLayout body=box(true);
        pad(body,20,12);
        String initial=old!=null?old.group:group.isEmpty()?db.getString("last",""):group;
        int split=Math.max(0,initial.length()-1);
        EditText name=field("Фамилия и имя",old==null?"":old.name,InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        EditText phone=field("+993 …",old==null?"":old.phone,InputType.TYPE_CLASS_PHONE);
        EditText grade=field("1–12",initial.substring(0,split),InputType.TYPE_CLASS_NUMBER);
        EditText letter=field("Б",initial.substring(split),InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS);
        body.addView(art(R.drawable.books),-1,dp(70));
        body.addView(label("Ученик",14,MUTED,true));
        body.addView(name);
        gap(body,12);
        body.addView(label("Класс и буква",14,MUTED,true));
        LinearLayout pair=box(false);
        grow(pair,grade);
        gap(pair,10);
        grow(pair,letter);
        body.addView(pair);
        gap(body,12);
        body.addView(label("Телефон родителя",14,MUTED,true));
        body.addView(phone);
        ScrollView content=new ScrollView(this);
        content.addView(body);
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle(old==null?"Новый ученик":"Карточка ученика")
            .setView(content).setNegativeButton("Отмена",null).setPositiveButton("Сохранить",null)
            .setNeutralButton(old==null?"Ещё":"Удалить",null).create();
        dialog.show();
        View.OnClickListener submit=v->{
            String g=grade.getText().toString().trim(), b=letter.getText().toString().trim();
            Pupil p=new Pupil(old==null?UUID.randomUUID().toString():old.id,name.getText().toString(),g+b,phone.getText().toString());
            if(p.name.length()<2||p.name.length()>60) { name.setError("От 2 до 60 символов");return; }
            if(!g.matches("[1-9]|1[0-2]")) {grade.setError("От 1 до 12");return;}
            if(!b.matches("[А-Яа-яЁёa-zA-Z]")) {letter.setError("Одна буква");return;}
            if(!p.valid()) {phone.setError("Введите от 7 до 15 цифр");return;}
            for(Pupil other:pupils) {
                if(other!=old&&other.name.equalsIgnoreCase(p.name)&&other.group.equals(p.group)&&other.phone.equals(p.phone)) {
                    name.setError("Уже есть в журнале");return;
                }
            }
            if(old!=null) pupils.remove(old);
            pupils.add(p);
            group=p.group;
            onlyAbsent=false;
            search.setText("");
            db.edit().putString("last",p.group).apply();
            save();
            if(v==dialog.getButton(-3)) {
                name.setText("");phone.setText("");name.requestFocus();
                toast("Сохранено • "+p.group);
            } else dialog.dismiss();
        };
        dialog.getButton(-1).setOnClickListener(submit);
        if(old==null) dialog.getButton(-3).setOnClickListener(submit);
        else dialog.getButton(-3).setOnClickListener(v->new AlertDialog.Builder(this)
            .setTitle("Удалить из журнала?").setMessage(old.name+" • "+old.group+"\nТакже удалятся отметки за все даты.")
            .setNegativeButton("Отмена",null).setPositiveButton("Удалить",(d,i)->{
                pupils.remove(old);
                SharedPreferences.Editor edit=db.edit();
                for(String key:db.getAll().keySet()) if(key.endsWith("/"+old.id)) edit.remove(key);
                edit.apply();
                save();
                dialog.dismiss();
            }).show());
    }
    void review() {
        if(!day.equals(LocalDate.now())) {day=LocalDate.now();reset();return;}
        render();
        if(queue.isEmpty()) return;
        ArrayList<Pupil> batch=new ArrayList<>(queue);
        LinearLayout body=box(true);
        pad(body,20,10);
        body.addView(label("Класс "+group+" • урок "+lesson+". Включены все отсутствующие этого класса, даже скрытые поиском. Снимите лишние галочки.",15,MUTED,false));
        ArrayList<CheckBox> chosen=new ArrayList<>();
        for(Pupil p:batch) {
            gap(body,12);
            CheckBox check=new CheckBox(this);
            check.setText(p.phone+"  ·  "+p.group);
            check.setTextColor(GREEN);
            check.setChecked(true);
            chosen.add(check);
            body.addView(check);
            body.addView(label(p.message(day,reason(p)),16,INK,false));
        }
        gap(body,14);
        body.addView(label("С SIM для SMS по умолчанию. Оператор может брать плату за каждую часть сообщения.",14,RED,true));
        ScrollView viewport=new ScrollView(this);
        viewport.addView(body);
        preview=new AlertDialog.Builder(this).setTitle("Сообщения родителям").setView(viewport)
            .setNegativeButton("Отмена",null).setPositiveButton("Отправить",null).show();
        Button confirm=preview.getButton(-1);
        Runnable recount=()->{
            int count=0;
            for(CheckBox c:chosen) if(c.isChecked()) count++;
            confirm.setEnabled(count>0);
            confirm.setText("Отправить ("+count+")");
        };
        for(CheckBox c:chosen) c.setOnCheckedChangeListener((v,on)->recount.run());
        recount.run();
        confirm.setOnClickListener(v->{
            if(!day.equals(LocalDate.now())) {preview.dismiss();render();return;}
            if(checkSelfPermission(Manifest.permission.SEND_SMS)!=PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{Manifest.permission.SEND_SMS},42);
                return;
            }
            if(!(SubscriptionManager.getDefaultSmsSubscriptionId() >= 0)) {
                toast("Выберите SIM для SMS по умолчанию в настройках телефона");
                return;
            }
            confirm.setEnabled(false);
            preview.dismiss();
            SmsManager manager=SmsManager.getSmsManagerForSubscriptionId(SubscriptionManager.getDefaultSmsSubscriptionId());
            for(int i=0;i<batch.size();i++) {
                Pupil p=batch.get(i);
                if(chosen.get(i).isChecked()&&p.eligible(day,LocalDate.now(),absent(p),state(p))) dispatch(manager,p);
            }
            render();
        });
    }
    @Override public void onRequestPermissionsResult(int code,String[] permissions,int[] results) {
        super.onRequestPermissionsResult(code,permissions,results);
        if(code==42) toast(results.length>0&&results[0]==PackageManager.PERMISSION_GRANTED
            ?"Разрешение получено. Нажмите «Отправить» ещё раз."
            :"SMS не отправлены. Разрешите отправку SMS в настройках приложения.");
    }
    void dispatch(SmsManager manager,Pupil p) {
        String key=p.event(day,reason(p)), token=UUID.randomUUID().toString();
        if(!db.edit().putString("sms/"+key,"pending").putString("token/"+key,token)
            .putInt("count/"+key,0).putInt("ok/"+key,0).commit()) {
            toast("Не удалось сохранить статус. Отправка отменена.");
            return;
        }
        try {
            ArrayList<String> parts=manager.divideMessage(p.message(day,reason(p)));
            ArrayList<PendingIntent> callbacks=new ArrayList<>();
            for(int i=0;i<parts.size();i++) {
                Intent result=new Intent(this,Receipt.class).setData(Uri.parse("uchitel://sms/"+token+"/"+i))
                    .putExtra("key",key).putExtra("total",parts.size()).putExtra("token",token);
                callbacks.add(PendingIntent.getBroadcast(this,0,result,PendingIntent.FLAG_ONE_SHOT|PendingIntent.FLAG_IMMUTABLE));
            }
            manager.sendMultipartTextMessage(p.phone,null,parts,callbacks,null);
        } catch(RuntimeException error) {
            db.edit().putString("sms/"+key,"failed").apply();
        }
    }
}
