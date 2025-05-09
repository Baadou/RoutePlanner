package fr.u_paris.gla.tuktuk.idfm;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class UnidentifiedStopEntryTest {

    @Test
    void testCreateUnidentifiedReturnsUniqueInstance() {
        UnidentifiedStopEntry s1 = UnidentifiedStopEntry.createuidentified(48.8566, 2.3522);
        UnidentifiedStopEntry s2 = UnidentifiedStopEntry.createuidentified(48.8566, 2.3522);

        // Même coordonnées => même instance (grâce au finder)
        assertSame(s1, s2);
    }

    @Test
    void testAddAndResolveSingleCandidate() {
        UnidentifiedStopEntry unidentified = UnidentifiedStopEntry.createuidentified(48.8566, 2.3522);
        StopEntry candidate = new StopEntry("Candidate", 48.8570, 2.3520);

        unidentified.addCandidate(candidate);

        StopEntry resolved = unidentified.resolve();
        assertNotNull(resolved);
        assertEquals(candidate.lname, resolved.lname);
    }

    @Test
    void testResolveWithNoCandidatesReturnsNull() {
        UnidentifiedStopEntry unidentified = UnidentifiedStopEntry.createuidentified(49.0, 2.3522);
        assertNull(unidentified.resolve());
    }

    @Test
    void testResolveChoosesClosestCandidate() {
        UnidentifiedStopEntry unidentified = UnidentifiedStopEntry.createuidentified(48.8566, 2.3522);
        StopEntry far = new StopEntry("Far", 48.8666, 2.3722);
        StopEntry close = new StopEntry("Close", 48.8567, 2.3523);

        unidentified.addCandidate(far);
        unidentified.addCandidate(close);

        StopEntry resolved = unidentified.resolve();
        assertEquals("Close", resolved.lname);
    }

    @Test
    void testAddAllCandidates() {
        UnidentifiedStopEntry unidentified = UnidentifiedStopEntry.createuidentified(47.8564, 2.3522);
        
        StopEntry candidateA = new StopEntry("A", 48.85, 2.35);   // Plus loin
        StopEntry candidateB = new StopEntry("B", 47.8565, 2.3523); // Très proche
    
        List<StopEntry> list = List.of(candidateA, candidateB);
        unidentified.addAllCandidates(list);
    
        StopEntry resolved = unidentified.resolve();
    
        assertNotNull(resolved, "Resolved stop should not be null");
        assertEquals(candidateB.lname, resolved.lname, "Resolved stop should be the closest one");
    }

    @Test
    void testSameCoodinates(){
        UnidentifiedStopEntry unidentified = UnidentifiedStopEntry.createuidentified(47.8564, 2.3522);
        UnidentifiedStopEntry unidentified2 = UnidentifiedStopEntry.createuidentified(47.8564, 2.3522);
        UnidentifiedStopEntry unidentified3 = UnidentifiedStopEntry.createuidentified(47, 2.3522);


        assertTrue(unidentified.equals(unidentified2));
        assertFalse(unidentified.equals(unidentified3));


    }

    

   

}