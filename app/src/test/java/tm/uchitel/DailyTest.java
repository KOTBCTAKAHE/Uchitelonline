package tm.uchitel;

import java.time.LocalDate;
import java.util.*;
import org.junit.Test;
import static org.junit.Assert.*;

public class DailyTest {
    LocalDate monday=LocalDate.of(2026,12,21);
    Pupil pupil(String name,String group) {return new Pupil(name,name,group,"12345678");}

    @Test public void noSunday() {
        for(int i=0;i<6;i++) assertTrue(Daily.schoolDay(monday.plusDays(i)));
        assertFalse(Daily.schoolDay(monday.minusDays(1)));
        assertEquals(monday.minusDays(2),Daily.latest(monday.minusDays(1)));
    }
    @Test public void grades() {
        List<Pupil> pupils=Arrays.asList(pupil("Вера","9Б"),pupil("Яна","10Б"),pupil("Анна","10Б"),pupil("Лев","10А"));
        pupils.sort(Daily.order(true,false));
        assertEquals("10А",pupils.get(0).group);
        assertEquals("Анна",pupils.get(1).name);
        assertEquals("9Б",pupils.get(3).group);
        pupils.sort(Daily.order(false,true));
        assertEquals("9Б",pupils.get(0).group);
        assertEquals("Яна",pupils.get(2).name);
    }
    @Test public void combinedShifts() {
        Pupil p=pupil("Имя","8В");
        Set<String> marks=new HashSet<>(Arrays.asList(p.event(monday,1,1),p.event(monday,1,6),
            p.event(monday,2,0),p.event(monday,2,4)));
        assertEquals("1-я смена · уроки 1, 6\n2-я смена · нет в школе",Daily.details(p,monday,marks::contains));
        assertEquals("",Daily.details(p,monday.plusDays(1),marks::contains));
        assertEquals("",Daily.details(pupil("Олег","8В"),monday,marks::contains));
    }
}
