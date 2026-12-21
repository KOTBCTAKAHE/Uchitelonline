package tm.uchitel;

import java.time.LocalTime;
import java.util.Locale;

final class Schedule {
    static final int COUNT=6, FIRST=8*60+30, LENGTH=45, STEP=LENGTH+5;
    static final int END=FIRST+(COUNT-1)*STEP+LENGTH;

    static int minute(LocalTime t) { return t.getHour()*60+t.getMinute(); }
    static int start(int lesson) { return FIRST+(lesson-1)*STEP; }
    static String time(int n) { return String.format(Locale.ROOT,"%02d:%02d",n/60,n%60); }
    static String range(int lesson) {
        return time(start(lesson))+"–"+time(start(lesson)+LENGTH);
    }
    // Keep the completed lesson open during its break.
    static int selected(int minute) {
        return Math.max(1,Math.min(COUNT,1+(minute-FIRST)/STEP));
    }
    static String status(int minute) {
        if(minute<FIRST) return "Первый урок начнётся в "+time(FIRST);
        if(minute>=END) return "Уроки закончились в "+time(END);
        int n=selected(minute);
        if(minute>=start(n)+LENGTH)
            return "Перемена · урок "+(n+1)+" в "+time(start(n+1));
        return "Сейчас урок "+n+"  ·  "+range(n);
    }
}
