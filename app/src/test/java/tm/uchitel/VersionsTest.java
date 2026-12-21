package tm.uchitel;
import org.junit.Test;
import static org.junit.Assert.*;
public class VersionsTest {
    @Test public void stableOnly() {
        assertTrue(Versions.newer("v3.10.0","3.9.9"));
        assertTrue(Versions.newer("v3.0.1","3.0.0"));
        assertFalse(Versions.newer("v3.0.0","3.0.0"));
        assertFalse(Versions.newer("v2.9.9","3.0.0"));
        assertThrows(IllegalArgumentException.class,()->Versions.newer("v3.0.1-beta","3.0.0"));
    }
}
