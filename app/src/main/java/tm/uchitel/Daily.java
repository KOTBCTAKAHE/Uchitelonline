package tm.uchitel;

import java.text.Collator;
import java.time.LocalDate;
import java.util.*;
import java.util.function.*;

final class Daily {
    /** Праздники и каникулы: пары «первый день, последний день». */
    private static volatile List<LocalDate[]> closed=Collections.emptyList();

    /** Формат: «2026-12-31~2027-01-10;2027-03-08~2027-03-08». Испорченные части пропускаются. */
    static List<LocalDate[]> ranges(String saved) {
        List<LocalDate[]> out=new ArrayList<>();
        for(String part:saved.split(";")) {
            String[] ends=part.split("~");
            if(ends.length!=2) continue;
            try {
                LocalDate a=LocalDate.parse(ends[0]), b=LocalDate.parse(ends[1]);
                if(!b.isBefore(a)) out.add(new LocalDate[]{a,b});
            } catch(java.time.DateTimeException ignored) {}
        }
        out.sort(Comparator.comparing(x->x[0]));
        return out;
    }
    static void closed(String saved) { closed=ranges(saved); }
    static boolean sunday(LocalDate d) { return d.getDayOfWeek().getValue()==7; }
    static boolean schoolDay(LocalDate d) {
        if(sunday(d)) return false;
        for(LocalDate[] r:closed) if(!d.isBefore(r[0])&&!d.isAfter(r[1])) return false;
        return true;
    }
    /** Последний учебный день не позже d. */
    static LocalDate latest(LocalDate d) {
        LocalDate x=d;
        for(int i=0;i<200&&!schoolDay(x);i++) x=x.minusDays(1);
        return schoolDay(x)?x:sunday(d)?d.minusDays(1):d;
    }

    /** Уважительные причины. Номер хранится рядом с отметкой о пропуске. */
    static final String[] REASONS={"","болезнь","семейные обстоятельства","соревнования или мероприятие","родители предупредили","другая уважительная причина"};
    static String reason(int code) { return code>0&&code<REASONS.length?REASONS[code]:""; }

    static Comparator<Pupil> order(boolean senior,boolean reverseName) {
        Collator ru=Collator.getInstance(new Locale("ru"));
        Comparator<Pupil> grades=Comparator.comparingInt(p->
            Integer.parseInt(p.group.substring(0,p.group.length()-1)));
        Comparator<Pupil> names=Comparator.comparing(p->p.name,ru);
        return (senior?grades.reversed():grades).thenComparing(p->p.group,ru)
            .thenComparing(reverseName?names.reversed():names);
    }

    /** Свой порядок внутри класса. Список уже разложен по классам; новые ученики встают в конец. */
    static void custom(List<Pupil> pupils,Function<String,String> saved) {
        for(int from=0,to;from<pupils.size();from=to) {
            String group=pupils.get(from).group;
            to=from+1;
            while(to<pupils.size()&&pupils.get(to).group.equals(group)) to++;
            String ids=saved.apply(group);
            if(ids==null||ids.isEmpty()) continue;
            List<String> order=Arrays.asList(ids.split(","));
            pupils.subList(from,to).sort(Comparator.comparingInt(p->{
                int i=order.indexOf(p.id);
                return i<0?Integer.MAX_VALUE:i;
            }));
        }
    }

    static String details(Pupil pupil,LocalDate day,Predicate<String> marked) { return details(pupil,day,marked,k->0); }
    static String details(Pupil pupil,LocalDate day,Predicate<String> marked,ToIntFunction<String> why) {
        List<String> lines=new ArrayList<>();
        for(int shift=1;shift<=2;shift++) {
            String prefix=shift+"-я смена · ";
            if(marked.test(pupil.event(day,shift,0))) {
                String reason=reason(why.applyAsInt(pupil.event(day,shift,0)));
                lines.add(prefix+"нет в школе"+(reason.isEmpty()?"":" · "+reason));
                continue;
            }
            List<String> lessons=new ArrayList<>();
            for(int n=1;n<=Schedule.COUNT;n++) {
                if(marked.test(pupil.event(day,shift,n))) lessons.add(Integer.toString(n));
            }
            if(!lessons.isEmpty()) lines.add(prefix+(lessons.size()==1?"урок ":"уроки ")+String.join(", ",lessons));
        }
        return String.join("\n",lines);
    }
}
