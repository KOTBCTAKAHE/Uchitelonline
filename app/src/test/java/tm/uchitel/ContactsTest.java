package tm.uchitel;

import org.junit.Test;
import static org.junit.Assert.*;

public class ContactsTest {
    @Test public void sameNumber() {
        for(String n:new String[]{"+99361234567","+993 61 23-45-67","8 61 23 45 67","61234567","00993 61 234567","993(61)234567","\u202a+993 61 23.45.67\u202c"})
            assertEquals(n,"99361234567",Contacts.key(n));
    }
    @Test public void differentNumbers() {
        assertNotEquals(Contacts.key("+79612345678"),Contacts.key("+99361234567"));
        assertNotEquals(Contacts.key("+99361234568"),Contacts.key("+99361234567"));
    }
}
