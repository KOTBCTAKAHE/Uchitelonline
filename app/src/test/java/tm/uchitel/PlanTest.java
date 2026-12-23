package tm.uchitel;

import java.time.*;
import java.util.*;
import org.json.JSONException;
import org.junit.*;
import static org.junit.Assert.*;

public class PlanTest {
    // 2026-12-23 — среда
    final LocalDate wednesday=LocalDate.of(2026,12,23);
    @After public void open() { Daily.closed(""); }

    @Test public void holidays() {
        Daily.closed("2026-12-31~2027-01-10;мусор;2026-05-05~2026-05-01;2026-12-24~2026-12-24");
        assertTrue(Daily.schoolDay(wednesday));
        assertFalse(Daily.schoolDay(wednesday.plusDays(1)));
        assertFalse(Daily.schoolDay(LocalDate.of(2027,1,10)));
        assertTrue(Daily.schoolDay(LocalDate.of(2027,1,11)));
        assertEquals(LocalDate.of(2026,12,30),Daily.latest(LocalDate.of(2027,1,5)));
        assertEquals(2,Daily.ranges("2026-12-31~2027-01-10;x;2026-12-24~2026-12-24").size());
    }
    @Test public void customOrder() {
        List<Pupil> list=new ArrayList<>();
        for(String[] x:new String[][]{{"a","Аманов А.","7А"},{"b","Бердыев Б.","7А"},{"c","Гельдыев Г.","7А"},{"d","Довлетов Д.","7А"},{"e","Атаев А.","8Б"},{"f","Нурыев Н.","8Б"}})
            list.add(new Pupil(x[0],x[1],x[2],""));
        // «x» уже удалён из класса, «b» и «d» добавлены позже
        Daily.custom(list,g->g.equals("7А")?"c,x,a":"");
        StringBuilder ids=new StringBuilder();
        for(Pupil p:list) ids.append(p.id);
        assertEquals("cabdef",ids.toString());
    }
    @Test public void nextLesson() {
        Map<String,String> plan=new HashMap<>();
        plan.put(Book.slot(3,1,2),"7А");
        plan.put(Book.slot(4,2,1),"9Ç");
        Reminder.Next n=Reminder.next(wednesday.atTime(8,0),plan::get);
        assertEquals("7А",n.group);
        assertEquals(wednesday.atTime(9,20),n.at);
        // Ровно в начале урока ищем уже следующий, иначе напоминание сработает дважды.
        n=Reminder.next(wednesday.atTime(9,20),plan::get);
        assertEquals("9Ç",n.group);
        assertEquals(wednesday.plusDays(1).atTime(13,35),n.at);
        Daily.closed("2026-12-24~2026-12-24");
        assertEquals(wednesday.plusDays(7).atTime(9,20),Reminder.next(wednesday.atTime(9,20),plan::get).at);
        assertNull(Reminder.next(wednesday.atTime(8,0),new HashMap<String,String>()::get));
    }
    @Test public void reasons() {
        Pupil p=new Pupil("1","Анна А.","7А","");
        String key=p.event(wednesday,1,0);
        assertEquals("1-я смена · нет в школе · болезнь",Daily.details(p,wednesday,key::equals,k->k.equals(key)?1:0));
        LocalDate past=LocalDate.of(2026,9,2);
        String old=p.event(past,1,0);
        Book.Summary s=new Book.Summary(p,YearMonth.of(2026,9),("away/"+old)::equals,k->k.equals(old)?1:0);
        if(!past.isAfter(LocalDate.now())) {
            assertEquals(1,s.excused);
            assertEquals(1,s.full);
            assertTrue(s.details.get(0).endsWith("болезнь"));
        }
    }
    @Test public void classToQrAndBack() throws JSONException {
        List<Pupil> pupils=new ArrayList<>();
        for(int i=0;i<43;i++) pupils.add(new Pupil("p"+i,"Ученик "+(char)('А'+i%30)+(char)('а'+i/30)+"ов","9Ç",i%5==0?"":"610000"+(10+i),i%3==0?"620000"+(10+i):""));
        pupils.add(new Pupil("x","Другой Класс","7А","61000001"));
        List<String> parts=ClassFile.export("9Ç",pupils);
        assertEquals(3,parts.size());
        List<Pupil> got=new ArrayList<>();
        for(String part:parts) {
            ClassFile f=ClassFile.parse(part,got);
            assertTrue(f.problems.toString(),f.problems.isEmpty());
            got.addAll(f.added);
        }
        assertEquals(43,got.size());
        for(int i=0;i<43;i++) {
            assertEquals(pupils.get(i).name,got.get(i).name);
            assertEquals(pupils.get(i).numbers(),got.get(i).numbers());
        }
        assertTrue(ClassFile.export("5Б",pupils).isEmpty());
    }
}
