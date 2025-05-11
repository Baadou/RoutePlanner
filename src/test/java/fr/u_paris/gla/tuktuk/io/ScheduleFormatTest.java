package fr.u_paris.gla.tuktuk.io;

import org.junit.jupiter.api.Test;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class ScheduleFormatTest {

    @Test
    public void testGetTripSequence_basicInput() {
        String input = "1,2,3";
        List<Integer> expected = List.of(1, 2, 3);
        List<Integer> result = ScheduleFormat.getTripSequence(input);

        assertEquals(expected, result);
    }

    @Test
    public void testGetTripSequence_singleValue() {
        String input = "4";
        List<Integer> expected = List.of(4);
        List<Integer> result = ScheduleFormat.getTripSequence(input);

        assertEquals(expected, result);
    }


    @Test
    public void testGetTripSequence_withSpaces() {
        String input = " 1 , 2 , 3 ";
        List<Integer> expected = List.of(1, 2, 3);
        List<Integer> result = ScheduleFormat.getTripSequence(input);

        assertEquals(expected, result);
        
    }

    
}
