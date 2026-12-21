package tm.uchitel;

import java.time.LocalTime;
import java.util.Locale;

final class Schedule {
    static final int COUNT=6, FIRST=8*60+30, SECOND=13*60+35, LENGTH=45, STEP=LENGTH+5;
    static final int DURATION=(COUNT-1)*STEP+LENGTH;

    static int minute(LocalTime t) { return t.getHour()*60+t.getMinute(); }
    static int shift(int minute) { return minute<SECOND?1:2; }
    static int start(int shift,int lesson) {
        return (shift==1?FIRST:SECOND)+(lesson-1)*STEP;
    }
    static String time(int n) { return String.format(Locale.ROOT,"%02d:%02d",n/60,n%60); }
    static String range(int shift,int lesson) {
        int begin=start(shift,lesson);
        return time(begin)+"–"+time(begin+LENGTH);
    }
    static int selected(int minute) {
        int elapsed=minute-start(shift(minute),1);
        return Math.max(1,Math.min(COUNT,1+elapsed/STEP));
    }
    static String status(int minute) {
        if(minute<FIRST) return "1-я смена начнётся в "+time(FIRST);
        if(minute>=SECOND+DURATION) return "Уроки закончились в "+time(SECOND+DURATION);
        if(minute>=FIRST+DURATION && minute<SECOND) return "Перерыв · 2-я смена в "+time(SECOND);
        int s=shift(minute), n=selected(minute);
        if(minute>=start(s,n)+LENGTH)
            return s+"-я смена · перемена до "+time(start(s,n+1));
        return s+"-я смена · урок "+n+" · "+range(s,n);
    }
}
