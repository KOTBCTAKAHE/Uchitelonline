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
        assertEquals("01.09.2026 • 1-я смена • Анна А. (10Б) — нет в школе.",a.message(day,0,1));
        assertEquals("01.09.2026 • 1-я смена • Анна А. (10Б) — нет на уроке № 3.",a.message(day,3,1));
        assertNotEquals(a.event(day,0),a.event(day,1));
        assertNotEquals(a.event(day,2),a.event(day,3));
        assertEquals("01.09.2026 • 2-я смена • Анна А. (10Б) — нет на уроке № 1.",a.message(day,1,2));
        assertNotEquals(a.event(day,1,1),a.event(day,2,1));
        assertNotEquals(a.event(day,1,0),a.event(day,2,0));
        assertEquals(a.event(day,0),a.key(day));
        assertNotEquals(a.key(day),a.key(day.plusDays(1)));
    }
    @Test public void templates() {
        assertTrue(Pupil.validTemplate(Pupil.template(0),true));
        assertTrue(Pupil.validTemplate(Pupil.template(1),false));
        assertFalse(Pupil.validTemplate("{имя}",false));
        assertFalse(Pupil.validTemplate("{имя} {урок}",true));
        assertFalse(Pupil.validTemplate("{номер} {имя}",true));
        assertEquals("10Б / Анна А. / 4",a.fill("{класс} / {имя} / {урок}",day,4,1));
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
