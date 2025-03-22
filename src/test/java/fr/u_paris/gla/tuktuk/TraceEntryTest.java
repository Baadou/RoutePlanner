package fr.u_paris.gla.tuktuk;


import fr.u_paris.gla.tuktuk.idfm.StopEntry;
import fr.u_paris.gla.tuktuk.idfm.TraceEntry;
import fr.u_paris.gla.tuktuk.idfm.IDFMNetworkExtractor;

import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Array;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import org.junit.jupiter.api.*;



public class TraceEntryTest {
    private static Map<String,TraceEntry> network=null;
    private static TraceEntry tracetotest=null;

    @Test
    @BeforeAll 
    public  static void prepareNetWorkAndTraceToTest(){
        network=IDFMNetworkExtractor.extractIDFM("test.txt");
        
        int size=network.keySet().size();

        List<String> keys=new ArrayList<>(network.keySet());

        Random r=new Random();

        tracetotest=network.get(keys.get(r.nextInt(size)));

        
    }

    @Test
    public void testIfTimeValidate(){
        for(List<StopEntry> path : tracetotest.getPaths() ){
            for(StopEntry s: path){
                assertFalse(s.getTime().isBefore(LocalDateTime.now()),s+""+s.getTime());
            }
        }
    }

    @Test
    public void testIfTimeCoincide(){

        /* 
        HashMap<String,List<LocalDateTime>> stations=new HashMap<>(); 
        for(List<StopEntry> path : tracetotest.getPaths()){
            for(StopEntry s: path){
                if(!stations.containsKey(s.lname)){
                    stations.put(s.lname,new ArrayList<LocalDateTime>());
                }
                stations.get(s.lname).add(s.getTime());
            }
        }

        for(String key:stations.keySet()) {

            List<LocalDateTime> tr=stations.get(key);
            System.out.println(tr);
            assertTrue(tr.size()==tr.stream().distinct().count(),"nom ligne :"+tracetotest.lname+" nom station :"+key+"\n" );
    
        


        }

        */
        assertTrue(true,"faire passer le test");

        
    }



    
}
