package tm.uchitel;

import java.time.LocalDate;
import java.util.Arrays;
import org.junit.*;
import static org.junit.Assert.*;

public class LanguageTest {
    @After public void russian() { L.tm=false; }

    @Test public void turkmen() {
        L.tm=true;
        assertEquals("1-nji çalşyk · 2-nji sapak · 09:20–10:05",L.t("1-я смена · урок 2 · 09:20–10:05"));
        assertEquals("23-nji dekabr, çarşenbe",L.t("среда, 23 декабря"));
        assertEquals("Maý 2026",L.t("Май 2026"));
        assertEquals("Mart 2026",L.t("Март 2026"));
        assertEquals("9Ç · 1-nji çalşyk · 6-njy sapak. Bir belgä bir umumy habar gidýär.".substring(0,2),L.t("Класс 9Ç").substring(0,2));
        assertEquals("10-njy",L.nth("10"));
        assertEquals("16-njy",L.nth("16"));
        assertEquals("20-nji",L.nth("20"));
        assertEquals("30-njy",L.nth("30"));
    }
    @Test public void namesAndMessagesStay() {
        L.tm=true;
        for(String s:new String[]{"Иванов Иван","Ýazow Döwlet","23.12 Аманов Батыр (7А): нет в школе / mekdebe gelmedi","+99361234567"})
            assertEquals(s,L.t(s));
    }
    @Test public void russianUntouched() { assertEquals("Журнал",L.t("Журнал")); }

    String sms(String name,int lesson) {
        Pupil p=new Pupil("1",name,"11Б","");
        LocalDate day=LocalDate.of(2026,12,23);
        return Pupil.merge(Arrays.asList(p.fill(Pupil.template(false,lesson==0),day,lesson,1),p.fill(Pupil.template(true,lesson==0),day,lesson,1)));
    }
    @Test public void shortSms() {
        assertEquals("23.12 Çaryýewa Jeren (11Б): нет в школе / mekdebe gelmedi",sms("Çaryýewa Jeren",0));
        assertEquals("23.12 Çaryýewa Jeren (11Б): нет на уроке № 2 / № 2 sapakda ýok",sms("Çaryýewa Jeren",2));
        // 70 знаков — одно SMS с русскими буквами
        assertTrue(sms("Garajaýewa-Öwezowa Oguljan",0).length()<=70);
        assertTrue(Pupil.validTemplate(Pupil.template(true,true),true)&&Pupil.validTemplate(Pupil.template(true,false),false));
        assertEquals("а\nб",Pupil.merge(Arrays.asList("а","б")));
    }
    @Test public void phoneIsOptional() {
        assertTrue(new Pupil("1","Ýazow Döwlet","9Ç","").valid());
        assertEquals("+99361000001",new Pupil("1","Ýazow Döwlet","9Ç","+993","61000001").phone);
    }
}
