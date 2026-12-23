package tm.uchitel;

import java.util.*;
import org.json.JSONException;
import org.junit.Test;
import static org.junit.Assert.*;

public class ClassFileTest {
    String file(String group,String pupils) {
        return "{\"format\":\"uchitel-class\",\"version\":1,\"classes\":[{\"class\":\""+group+"\",\"pupils\":["+pupils+"]}]}";
    }
    @Test public void sample() throws JSONException {
        ClassFile f=ClassFile.parse("\ufeff"+ClassFile.sample(),Collections.emptyList());
        assertEquals(3,f.added.size());
        assertTrue(f.problems.isEmpty());
        assertEquals("+99362000001",f.added.get(0).second);
        assertEquals("",f.added.get(1).second);
        assertEquals(3,ClassFile.parse(ClassFile.sample(),f.added).same);
    }
    @Test public void keepsIdAndSecondPhone() throws JSONException {
        Pupil old=new Pupil("id1","Аманов Батыр","7А","61000001","62000001");
        // «7A» латиницей, номер числом без +993
        ClassFile f=ClassFile.parse(file("7A","{\"name\":\"аманов  батыр\",\"phone\":65000009,\"phone2\":null}"),Collections.singletonList(old));
        assertEquals(0,f.added.size());
        Pupil p=f.updated.get(0);
        assertEquals("id1",p.id);
        assertEquals("7А",p.group);
        assertEquals("Аманов Батыр",p.name);
        assertEquals("+99365000009",p.phone);
        assertEquals("+99362000001",p.second);
    }
    @Test public void reportsBadRows() throws JSONException {
        ClassFile f=ClassFile.parse(file("7А","{\"name\":\"Без Номера\"},{\"name\":\"Плохой Номер\",\"phone\":\"123\"},{\"name\":\"Я\",\"phone\":\"61000001\"},5,"+
            "{\"name\":\"Норма Один\",\"phone\":\"61000001\"},{\"name\":\"Норма Один\",\"phone\":\"61000002\"},"+
            "{\"name\":\"Два Номера\",\"phone\":\"61000001\",\"phone2\":\"61000001\"}"),Collections.emptyList());
        assertEquals(2,f.added.size());
        assertEquals(5,f.problems.size());
        assertEquals(1,ClassFile.parse(file("13Б",""),Collections.emptyList()).problems.size());
    }
    @Test public void plainText() throws JSONException {
        ClassFile f=ClassFile.parse("7а класс:\r\n1. Аманов Батыр; 61000001; +993 62 00-00-01\nАтаева Огулджан 61 00 00 02\n"+
            "Бердыев Мерген — +99361000003, 62000003\n\n8 «Б»\nГельдыева Айна\t61000004\nБез номера",Collections.emptyList());
        assertEquals(5,f.added.size());
        assertEquals(0,f.problems.size());
        assertTrue(f.added.get(4).numbers().isEmpty());
        assertEquals("Аманов Батыр",f.added.get(0).name);
        assertEquals("+99362000001",f.added.get(0).second);
        assertEquals("+99361000002",f.added.get(1).phone);
        assertEquals("Бердыев Мерген",f.added.get(2).name);
        assertEquals("+99362000003",f.added.get(2).second);
        assertEquals("8Б",f.added.get(3).group);
    }
    @Test public void turkmenLetters() throws JSONException {
        ClassFile f=ClassFile.parse("9ç\nŞamyradowa Ogulnar; 61000001\nÝazow Döwlet",Collections.emptyList());
        assertEquals("9Ç",f.added.get(0).group);
        assertEquals("Ýazow Döwlet",f.added.get(1).name);
        // Повторный импорт без телефона не стирает сохранённый номер.
        assertEquals(2,ClassFile.parse("9Ç\nŞamyradowa Ogulnar\nÝazow Döwlet",f.added).same);
    }
    @Test public void excelTable() throws JSONException {
        ClassFile f=ClassFile.parse("7А\tАманов Батыр\t61000001\t\n10В\tАтаева Огулджан\t61000002\t62000002",Collections.emptyList());
        assertEquals(Arrays.asList("7А","10В"),new ArrayList<>(f.groups));
        assertEquals("",f.added.get(0).second);
        assertEquals("+99362000002",f.added.get(1).second);
    }
    @Test public void rejectsOtherFiles() {
        for(String s:new String[]{"https://example.com","Аманов Батыр; 61000001"})
            assertThrows(JSONException.class,()->ClassFile.parse(s,Collections.emptyList()));
        for(String s:new String[]{"","[]","{}","{\"app\":\"tm.uchitel\"}","{\"format\":\"uchitel-class\",\"version\":2,\"classes\":[]}","{\"format\":\"uchitel-class\",\"version\":1}"})
            assertThrows(JSONException.class,()->ClassFile.parse(s,Collections.emptyList()));
    }
}
