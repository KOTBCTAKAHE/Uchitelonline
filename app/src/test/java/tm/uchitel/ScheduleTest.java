package tm.uchitel;

import org.junit.Test;
import static org.junit.Assert.*;

public class ScheduleTest {
    @Test public void bothShifts() {
        String[][] ranges={
            {"08:30–09:15","09:20–10:05","10:10–10:55","11:00–11:45","11:50–12:35","12:40–13:25"},
            {"13:35–14:20","14:25–15:10","15:15–16:00","16:05–16:50","16:55–17:40","17:45–18:30"}
        };
        for(int s=1;s<=2;s++) for(int n=1;n<=6;n++) {
            int begin=(s==1?510:815)+(n-1)*50;
            assertEquals(ranges[s-1][n-1],Schedule.range(s,n));
            for(int i=0;i<45;i++) {
                assertEquals(s,Schedule.shift(begin+i));
                assertEquals(n,Schedule.selected(begin+i));
                assertTrue(Schedule.status(begin+i).contains("урок "+n+" "));
            }
            if(n<6) for(int i=45;i<50;i++) {
                assertEquals(n,Schedule.selected(begin+i));
                assertTrue(Schedule.status(begin+i).contains("перемена"));
            }
        }
        for(int m=805;m<815;m++) {
            assertEquals(1,Schedule.shift(m));
            assertEquals(6,Schedule.selected(m));
            assertEquals("Перерыв · 2-я смена в 13:35",Schedule.status(m));
        }
        assertEquals("1-я смена начнётся в 08:30",Schedule.status(509));
        assertEquals("Уроки закончились в 18:30",Schedule.status(1110));
        for(int i=0;i<1440;i++) assertTrue(Schedule.selected(i)>=1 && Schedule.selected(i)<=6);
    }
}
