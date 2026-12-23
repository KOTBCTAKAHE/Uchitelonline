package tm.uchitel;

import android.app.*;
import android.content.*;
import android.os.Build;
import java.time.*;
import java.util.function.Function;

/** Напоминание о перекличке в начале урока, для которого в расписании указан класс. */
public class Reminder extends BroadcastReceiver {
    static final String ON="remind", FIRE="tm.uchitel.REMIND", CHANNEL="lessons", OPEN="roll";

    static final class Next {
        final LocalDateTime at;
        final int shift,lesson;
        final String group;
        Next(LocalDateTime at,int shift,int lesson,String group) {this.at=at;this.shift=shift;this.lesson=lesson;this.group=group;}
    }
    /** Ближайший урок строго после now. Воскресенья, праздники и каникулы пропускаются. */
    static Next next(LocalDateTime now,Function<String,String> plan) {
        for(int i=0;i<=120;i++) {
            LocalDate day=now.toLocalDate().plusDays(i);
            if(!Daily.schoolDay(day)) continue;
            for(int s=1;s<=2;s++) for(int n=1;n<=Schedule.COUNT;n++) {
                String group=plan.apply(Book.slot(day.getDayOfWeek().getValue(),s,n));
                LocalDateTime at=day.atStartOfDay().plusMinutes(Schedule.start(s,n));
                if(group!=null&&!group.isEmpty()&&at.isAfter(now)) return new Next(at,s,n,group);
            }
        }
        return null;
    }
    static void schedule(Context c) {
        SharedPreferences db=c.getSharedPreferences("journal",0);
        AlarmManager alarms=c.getSystemService(AlarmManager.class);
        Intent intent=new Intent(c,Reminder.class).setAction(FIRE);
        Next next=null;
        if(db.getBoolean(ON,false)) {
            Daily.closed(db.getString("holidays",""));
            next=next(LocalDateTime.now(),slot->db.getString(slot,""));
        }
        if(next!=null) intent.putExtra("group",next.group).putExtra("lesson",next.lesson)
            .putExtra("at",next.at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli());
        PendingIntent fire=PendingIntent.getBroadcast(c,1,intent,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        alarms.cancel(fire);
        if(next==null) return;
        long at=intent.getLongExtra("at",0);
        try {
            if(Build.VERSION.SDK_INT<31||alarms.canScheduleExactAlarms()) {
                alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,at,fire);
                return;
            }
        } catch(SecurityException ignored) {}
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,at,fire);
    }
    @Override public void onReceive(Context c,Intent intent) {
        SharedPreferences db=c.getSharedPreferences("journal",0);
        // После перезагрузки, обновления приложения или смены времени только ставим новый будильник.
        if(FIRE.equals(intent.getAction())&&db.getBoolean(ON,false)) {
            long late=System.currentTimeMillis()-intent.getLongExtra("at",0);
            if(late>=0&&late<Schedule.LENGTH*60_000L) show(c,db,intent.getStringExtra("group"),intent.getIntExtra("lesson",1),Schedule.LENGTH*60_000L-late);
        }
        schedule(c);
    }
    static void show(Context c,SharedPreferences db,String group,int lesson,long life) {
        L.load(db);
        NotificationManager manager=c.getSystemService(NotificationManager.class);
        // Без звука: в классе достаточно вибрации.
        NotificationChannel channel=new NotificationChannel(CHANNEL,L.t("Начало урока"),NotificationManager.IMPORTANCE_DEFAULT);
        channel.setSound(null,null);
        channel.enableVibration(true);
        manager.createNotificationChannel(channel);
        Intent open=new Intent(c,Journal.class).putExtra(OPEN,true).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP);
        try {
            manager.notify(1,new Notification.Builder(c,CHANNEL).setSmallIcon(R.drawable.attendance).setColor(Journal.WOOL)
                .setContentTitle(L.t(group+" · урок "+lesson)).setContentText(L.t("Нажмите, чтобы провести перекличку"))
                .setContentIntent(PendingIntent.getActivity(c,2,open,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE))
                .setAutoCancel(true).setTimeoutAfter(life).build());
        } catch(SecurityException ignored) {}
    }
}
