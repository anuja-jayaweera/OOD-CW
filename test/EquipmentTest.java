import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EquipmentTest {

    @Test
    void constructorTrimsAndLowercasesName() {
        Equipment eq = new Equipment("  Climbing Equipment  ");
        assertEquals("climbing equipment", eq.getName());
        assertEquals("climbing equipment", eq.toString());
    }

    @Test
    void constructorRejectsNullOrBlankName() {
        assertThrows(IllegalArgumentException.class, () -> new Equipment(null));
        assertThrows(IllegalArgumentException.class, () -> new Equipment(""));
        assertThrows(IllegalArgumentException.class, () -> new Equipment("   "));
    }

    @Test
    void equalsAndHashCodeAreCaseAndWhitespaceInsensitive() {
        Equipment e1 = new Equipment("Animal Carrier");
        Equipment e2 = new Equipment("  animal carrier ");
        Equipment e3 = new Equipment("snake tongs");

        assertEquals(e1, e2);
        assertEquals(e1.hashCode(), e2.hashCode());
        assertNotEquals(e1, e3);
        assertNotEquals(e1, null);
        assertNotEquals(e1, "animal carrier");
    }
}