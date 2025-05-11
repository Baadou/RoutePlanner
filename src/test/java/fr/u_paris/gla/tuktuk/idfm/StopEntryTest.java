package fr.u_paris.gla.tuktuk.idfm;


import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class StopEntryTest {

   
    

    

    @Test
    void testEqualsAndHashCode() {
        StopEntry stop1 = new StopEntry("Stop", 48.8566, 2.3522);
        StopEntry stop2 = new StopEntry("Stop", 48.8566, 2.3522);
        StopEntry stop3 = new StopEntry("Other Stop", 48.8566, 2.3522);

        assertEquals(stop1, stop2);
        assertEquals(stop1.hashCode(), stop2.hashCode());

        assertNotEquals(stop1, stop3);
        assertNotEquals(stop1.hashCode(), stop3.hashCode());
    }




    @Test
    void testCompareTo() {
        StopEntry stop1 = new StopEntry("A", 48.85, 2.35);
        StopEntry stop2 = new StopEntry("B", 48.85, 2.36);
        StopEntry stop3 = new StopEntry("A", 48.85, 2.35);

        assertTrue(stop1.compareTo(stop2) < 0);
        assertTrue(stop2.compareTo(stop1) > 0);
        assertEquals(0, stop1.compareTo(stop3));
    }
}

