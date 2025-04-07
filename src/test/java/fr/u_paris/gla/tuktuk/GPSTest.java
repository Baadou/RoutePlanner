package fr.u_paris.gla.tuktuk;

import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.*;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import fr.u_paris.gla.tuktuk.utils.GPS;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.params.provider.Arguments.arguments;

public class GPSTest {

    @ParameterizedTest
    @MethodSource("latlonExpectProvider")
    void testCalculateDistance(double lat1,double lon1,double lat2,double lon2,double expected){
        double distance =GPS.distance(lat1, lon1, lat2, lon2);
        double tolerance=0.05;
        double lowerbound=expected*(1-tolerance);
        double upperbound=expected*(1+tolerance);
        assertTrue(distance>=lowerbound || distance <=upperbound );

    }

    static Stream<Arguments> latlonExpectProvider(){
        return Stream.of(
            arguments(48.95044524596032,3.1240962202546325,48.94340574072161,3.1225367926082375,0.791),
            arguments(48.94340574072161, 3.1225367926082375,48.944330780090674, 3.1146481990445745,0.585),
            arguments(48.944330780090674, 3.1146481990445745,48.945744645573264, 3.1024598788864193,0.904),
            arguments(48.945744645573264, 3.1024598788864193,48.94721184888083, 3.0894381821235553,0.965),
            arguments(48.94721184888083, 3.0894381821235553,48.94749519266643, 3.083076520713409,0.465),            
            arguments(48.94749519266643, 3.083076520713409,48.94793184189706, 3.075499918137517,0.555),
            arguments(48.94793184189706, 3.075499918137517,48.95365176076526, 3.0743339532532765,0.641),
            arguments(48.95365176076526, 3.0743339532532765,48.95414840263293, 3.0709347116215975,0.254),
            arguments(48.95414840263293, 3.0709347116215975,48.95590447049041, 3.066485614785555,0.379),
            arguments(48.95590447049041, 3.066485614785555,48.95708124088829, 3.0200731269261194,3.392)
            

        );
    }

    @Test
    void testSameCordinates(){
        double distance =GPS.distance(48.95044524596032,3.1240962202546325, 48.95044524596032,3.1240962202546325);
        assertEquals(0, distance);

    }
    
}
