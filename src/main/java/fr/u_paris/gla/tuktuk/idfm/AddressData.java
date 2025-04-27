package fr.u_paris.gla.tuktuk.idfm;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Optional;


public class AddressData {
	
	private static final int INDEX_VILLE=2;
    private static final int INDEX_NUMERO=0;
    private static final int INDEX_RUE=1;
    private static final int INDEX_LATITUDE=3;
    private static final int INDEX_LONGITUDE=4;
    
    
    private  HashMap<String,Rue> adresses;
    
    public AddressData() {
    	adresses=new HashMap<>();
    }
    
    private static class Numero{
    	HashMap<String,Coordinate> coordinates=new HashMap<>();
    	
    	public void addNewCoordinates(String numero,double lat,double longi) {
    		if(coordinates.containsKey(numero)) return;
    		coordinates.put(numero, new Coordinate(lat,longi));
    	}
    	
    	public Optional<Coordinate> getCoordinates(String numero) {
    		System.out.println(numero);
    		if(!coordinates.containsKey(numero)) return Optional.empty();
    		return Optional.of(coordinates.get(numero));
    		
    		
    	}
    	
    }
    private static class Rue{
    	HashMap<String,Numero> numeros=new HashMap<>();
    	public void addNewCoordinates(String name,String numero,double lat,double longi) {
    		Numero nb;
    		if(numeros.containsKey(name)) {
    			nb=numeros.get(name);
    		}else {
    			nb=new Numero();
    			numeros.put(name, nb);
    		}
			nb.addNewCoordinates(numero, lat, longi);
    	}
    	
    	public Optional<Coordinate> getCoordinates(String name,String numero) {
    		System.out.println( name+" "+numero);
    		if(!numeros.containsKey(name)) return Optional.empty();
    		return numeros.get(name).getCoordinates(numero);
    		
    	}
    	
    }
    
    public static class Coordinate{
    	final double longitude,latitude;
    	public Coordinate(double lat,double longi) {
    		this.latitude=lat;
    		this.longitude=longi;
    	}
    	
    }
    

   
    
    
    public void addAddress(String[] line) {
    	
        
        for(int i=0;i<line.length;i++) {
        	line[i]=line[i].toLowerCase();
        }
        Rue rues;
        if(adresses.containsKey(line[INDEX_VILLE])) {
        	rues=adresses.get(line[INDEX_VILLE]);
        }else {
        	rues=new Rue();
        	adresses.put(line[INDEX_VILLE], rues);
        }
    	rues.addNewCoordinates(line[INDEX_RUE],line[INDEX_NUMERO],Double.parseDouble(line[INDEX_LATITUDE]),Double.parseDouble(line[INDEX_LONGITUDE]));
    }
    
    public Optional<Coordinate> getCoordination(String ville, String rue,String numero) {
    	System.out.println(ville +" "+ rue+" "+numero);
    	Rue rues;
    	if(!adresses.containsKey(ville))return Optional.empty();
    	rues=adresses.get(rue);
    	return rues.getCoordinates(rue, numero);
    	
    }

}
