package tm.uchitel;

import org.junit.Test;
import static org.junit.Assert.*;
import java.time.LocalDate;

public class PupilTest {
    Pupil a = new Pupil("a"," Анна  А. ","10б","+993 (61) 00-00-00");
    LocalDate day = LocalDate.of(2026, 9, 1);

    @Test public void validate() {
        assertTrue(a.valid());
        assertEquals("+99361000000", a.phone);
        assertFalse(new Pupil("b","Имя","13Б","123456789").valid());
        assertFalse(new Pupil("b","Имя","3Б","123;456789").valid());
    }
    @Test public void personalize() {
        assertEquals("01.09.2026 • Анна А. (10Б) — нет в школе.",a.message(day,0));
        assertEquals("01.09.2026 • Анна А. (10Б) — нет на уроке № 3.",a.message(day,3));
        assertNotEquals(a.event(day,0),a.event(day,1));
        assertNotEquals(a.event(day,2),a.event(day,3));
        assertEquals(a.event(day,0),a.key(day));
        assertNotEquals(a.key(day),a.key(day.plusDays(1)));
    }
    @Test public void preventDuplicates() {
        assertFalse(a.eligible(day,day,false,""));
        assertFalse(a.eligible(day,day,true,"sent"));
        assertFalse(a.eligible(day,day,true,"pending"));
        assertFalse(a.eligible(day,day.plusDays(1),true,""));
        assertTrue(a.eligible(day,day,true,"failed"));
        assertTrue(a.eligible(day,day,true,""));
    }
}
