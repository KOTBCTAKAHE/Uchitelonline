package tm.uchitel;

import org.junit.Test;
import static org.junit.Assert.*;

public class ScheduleTest {
    @Test public void schoolDay() {
        String[] ranges={"08:30–09:15","09:20–10:05","10:10–10:55",
            "11:00–11:45","11:50–12:35","12:40–13:25"};
        assertEquals(6,Schedule.COUNT);
        for(int n=1;n<=6;n++) {
            int begin=510+(n-1)*50;
            assertEquals(ranges[n-1],Schedule.range(n));
            for(int i=0;i<45;i++) {
                assertEquals(n,Schedule.selected(begin+i));
                assertTrue(Schedule.status(begin+i).startsWith("Сейчас урок "+n+" "));
            }
            if(n<6) for(int i=45;i<50;i++) {
                assertEquals(n,Schedule.selected(begin+i));
                assertTrue(Schedule.status(begin+i).startsWith("Перемена"));
            }
        }
        assertEquals("Перемена · урок 2 в 09:20",Schedule.status(555));
        assertEquals("Первый урок начнётся в 08:30",Schedule.status(509));
        assertEquals("Уроки закончились в 13:25",Schedule.status(805));
        for(int i=0;i<1440;i++) assertTrue(Schedule.selected(i)>=1 && Schedule.selected(i)<=6);
    }
}
