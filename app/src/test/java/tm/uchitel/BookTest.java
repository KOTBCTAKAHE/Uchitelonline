package tm.uchitel;
import java.time.*;
import java.util.*;
import org.junit.Test;
import static org.junit.Assert.*;

public class BookTest {
    @Test public void sharedNumbers() {
        Pupil p=new Pupil("A","Test","10Б","61 12 34 56","+993-62-123456");
        assertTrue(p.valid());
        assertEquals(Arrays.asList("+99361123456","+99362123456"),p.numbers());
        assertFalse(new Pupil("A","Test","10Б","61123456","99361123456").valid());
        assertEquals("+99361123456",Pupil.normalize("861123456"));
        assertEquals(1,new Pupil("A","Test","10Б","61123456").numbers().size());
    }
    @Test public void perRecipient() {
        Map<String,Book.Packet> items=new LinkedHashMap<>();
        Book.include(items,"parent","p1","one","",false);
        Book.include(items,"parent","p2","two","failed",false);
        for(String status:Arrays.asList("sent","pending","partial"))
            Book.include(items,"other","skip","third",status,false);
        assertEquals(1,items.size());
        assertEquals("one\ntwo",items.get("parent").text());
        items.clear();
        Book.include(items,"parent","p1","one","",true);
        Book.include(items,"parent","p2","two","failed",true);
        assertEquals("two",items.get("parent").text());
    }
    @Test public void monthly() {
        Pupil p=new Pupil("id","Test","10Б","61123456");
        LocalDate d=LocalDate.of(2024,1,1);
        Set<String> flags=new HashSet<>(Arrays.asList("away/"+p.event(d,1,0),"away/"+p.event(d,1,3),
            "away/"+p.event(d.plusDays(1),2,1),"late/"+p.event(d.plusDays(1),2,2)));
        Book.Summary s=new Book.Summary(p,YearMonth.from(d),flags::contains);
        assertEquals(1,s.full); assertEquals(1,s.lessons);assertEquals(1,s.late);assertEquals(2,s.days);
        assertNotEquals(Book.slot(1,1,2),Book.slot(1,2,2));
    }
}
