package fr.u_paris.gla.tuktuk;

import fr.u_paris.gla.tuktuk.idfm.StopEntry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import org.junit.jupiter.api.*;


public class StopEntryTest{

    @Test 
    public void calculArrivedTimeinSameDay(){

        double latitude1 =48.95227944422277;
        double longitude1=3.0191837681719766;

        double latitude2=48.95700929268527;
        double longitude2=3.0201277198313794;

        LocalDateTime depart=LocalDateTime.of(LocalDate.now(),LocalTime.of(17, 22, 00));

        LocalDateTime expected=LocalDateTime.of(LocalDate.now(),LocalTime.of(17,22,53));

        LocalDateTime actual=StopEntry.calculArrivedTime(latitude1, longitude1, latitude2, longitude2, depart);

        assertEquals(expected,actual);

        

    }

    @Test 
    public void calculArrivedNextDay(){

        double latitude1 =48.95227944422277;
        double longitude1=3.0191837681719766;

        double latitude2=48.95700929268527;
        double longitude2=3.0201277198313794;

        LocalDateTime depart=LocalDateTime.of(LocalDate.now(),LocalTime.of(23, 59, 50));

        LocalDateTime expected=LocalDateTime.of(LocalDate.now().plusDays(1),LocalTime.of(00,00,43));

        LocalDateTime actual=StopEntry.calculArrivedTime(latitude1, longitude1, latitude2, longitude2, depart);

        boolean test= (Math.abs( ((double) (actual.getSecond()-expected.getSecond()) )) < 5 ) ;

        assertTrue(test,"TEST NEXT DAY");

        

    }


}
