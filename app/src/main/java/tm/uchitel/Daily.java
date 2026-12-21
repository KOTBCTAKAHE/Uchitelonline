package tm.uchitel;

import java.text.Collator;
import java.time.LocalDate;
import java.util.*;
import java.util.function.Predicate;

final class Daily {
    static boolean schoolDay(LocalDate d) { return d.getDayOfWeek().getValue()!=7; }

    static LocalDate latest(LocalDate d) { return schoolDay(d)?d:d.minusDays(1); }

    static Comparator<Pupil> order(boolean senior,boolean reverseName) {
        Collator ru=Collator.getInstance(new Locale("ru"));
        Comparator<Pupil> grades=Comparator.comparingInt(p->
            Integer.parseInt(p.group.substring(0,p.group.length()-1)));
        Comparator<Pupil> names=Comparator.comparing(p->p.name,ru);
        return (senior?grades.reversed():grades).thenComparing(p->p.group,ru)
            .thenComparing(reverseName?names.reversed():names);
    }

    static String details(Pupil pupil,LocalDate day,Predicate<String> marked) {
        List<String> lines=new ArrayList<>();
        for(int shift=1;shift<=2;shift++) {
            String prefix=shift+"-я смена · ";
            if(marked.test(pupil.event(day,shift,0))) {
                lines.add(prefix+"нет в школе");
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
