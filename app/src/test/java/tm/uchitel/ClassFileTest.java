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
        ClassFile f=ClassFile.parse(file("7А","{\"name\":\"Без Номера\"},{\"name\":\"Я\",\"phone\":\"61000001\"},5,"+
            "{\"name\":\"Норма Один\",\"phone\":\"61000001\"},{\"name\":\"Норма Один\",\"phone\":\"61000002\"},"+
            "{\"name\":\"Два Номера\",\"phone\":\"61000001\",\"phone2\":\"61000001\"}"),Collections.emptyList());
        assertEquals(1,f.added.size());
        assertEquals(5,f.problems.size());
        assertEquals(1,ClassFile.parse(file("13Б",""),Collections.emptyList()).problems.size());
    }
    @Test public void rejectsOtherFiles() {
        for(String s:new String[]{"","[]","{}","{\"app\":\"tm.uchitel\"}","{\"format\":\"uchitel-class\",\"version\":2,\"classes\":[]}","{\"format\":\"uchitel-class\",\"version\":1}"})
            assertThrows(JSONException.class,()->ClassFile.parse(s,Collections.emptyList()));
    }
}
