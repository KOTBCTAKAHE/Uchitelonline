package tm.uchitel;

import java.time.*;
import java.util.*;
import java.util.function.*;

final class Book {
    static String slot(int weekday,int shift,int lesson) {
        return "plan/"+weekday+"/"+shift+"/"+lesson;
    }
    static String dest(Pupil p,String number,LocalDate day,int shift,int reason) {
        return "to/"+number+"/"+p.event(day,shift,reason);
    }
    static class Packet {
        final String phone;
        final LinkedHashMap<String,String> lines=new LinkedHashMap<>();
        boolean failed;
        Packet(String phone){ this.phone=phone; }
        String text(){ return String.join("\n",lines.values()); }
    }
    static void include(Map<String,Packet> out,String number,String key,String text,String status,boolean retry) {
        if(!"failed".equals(status)&&(!status.isEmpty()||retry)) return;
        Packet item=out.computeIfAbsent(number,Packet::new);
        item.lines.put(key,text);
        item.failed|="failed".equals(status);
    }
    static final class Summary {
        final Pupil pupil;
        int full,lessons,late,days,excused;
        final List<String> details=new ArrayList<>();
        Summary(Pupil p,YearMonth month,Predicate<String> flag) { this(p,month,flag,k->0); }
        Summary(Pupil p,YearMonth month,Predicate<String> flag,ToIntFunction<String> why) {
            pupil=p;
            for(int d=1;d<=month.lengthOfMonth();d++) {
                LocalDate date=month.atDay(d);
                if(!Daily.schoolDay(date)||date.isAfter(LocalDate.now())) continue;
                boolean missing=false, whole=false, excuse=false;
                for(int s=1;s<=2;s++) {
                    if(flag.test("away/"+p.event(date,s,0))) {
                        missing=true; whole=true;
                        String reason=Daily.reason(why.applyAsInt(p.event(date,s,0)));
                        if(!reason.isEmpty()) excuse=true;
                        details.add(d+" число · "+s+" смена · весь день"+(reason.isEmpty()?"":" · "+reason));
                        continue;
                    }
                    List<String> missed=new ArrayList<>();
                    for(int n=1;n<=6;n++) {
                        String event=p.event(date,s,n);
                        if(flag.test("away/"+event)) {
                            lessons++; missing=true; missed.add(""+n);
                        } else if(flag.test("late/"+event)) {
                            late++;
                            details.add(d+" число · "+s+" смена · опоздание на "+n+" урок");
                        }
                    }
                    if(!missed.isEmpty()) details.add(d+" число · "+s+" смена · пропуски: "+String.join(", ",missed));
                }
                if(missing) days++;
                if(whole) full++;
                if(excuse) excused++;
            }
        }
        String line(){return "Дней целиком: "+full+"  ·  Отдельных уроков: "+lessons+"  ·  Опозданий: "+late+(excused>0?"  ·  По уважительной: "+excused:"");}
    }
    static String csv(String input) {
        String safe=input.trim().matches("(?s)^[=+@-].*")?"'"+input:input;
        return "\""+safe.replace("\"","\"\"")+"\"";
    }
}
