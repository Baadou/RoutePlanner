package fr.u_paris.gla.tuktuk.idfm;

import java.io.File;
import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.nio.file.Path;
import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Stream;
import java.util.Scanner;
import java.net.URISyntaxException;

import com.opencsv.CSVParser;
import com.opencsv.CSVParserBuilder;
import com.opencsv.CSVReader;
import com.opencsv.CSVReaderBuilder;
import com.opencsv.exceptions.CsvValidationException;

import fr.u_paris.gla.tuktuk.idfm.AddressData.Coordinate;
import fr.u_paris.gla.tuktuk.utils.CSVTools;

public class IDFAddressManager {

    private static final Logger LOGGER = Logger
            .getLogger(IDFMNetworkExtractor.class.getName());

    private static final String VAL_DOISE_URL = "https://data.iledefrance.fr/api/explore/v2.1/catalog/datasets/base-adresse-95/exports/csv?lang=fr&timezone=Europe%2FBerlin&use_labels=true&delimiter=%3B"; // https://data.iledefrance.fr/explore/dataset/base-adresse-95/information/
    private static final String YVELINES_URL = "https://data.iledefrance.fr/api/explore/v2.1/catalog/datasets/base-adresse-78/exports/csv?lang=fr&timezone=Europe%2FBerlin&use_labels=true&delimiter=%3B"; // https://data.iledefrance.fr/explore/dataset/base-adresse-78/information/
    private static final String PARIS_URL = "https://data.iledefrance.fr/api/explore/v2.1/catalog/datasets/base-dadresses-nationale-ouverte-bano-paris/exports/csv?lang=fr&timezone=Europe%2FBerlin&use_labels=true&delimiter=%3B"; // https://data.iledefrance.fr/explore/dataset/base-dadresses-nationale-ouverte-bano-paris/information/
    private static final String SEINE_ET_MARNE_URL = "https://data.iledefrance.fr/api/explore/v2.1/catalog/datasets/base-adresse-77/exports/csv?lang=fr&timezone=Europe%2FBerlin&use_labels=true&delimiter=%3B"; // https://data.iledefrance.fr/explore/dataset/base-adresse-77/information/
    private static final String ESSONNE_URL = "https://data.iledefrance.fr/api/explore/v2.1/catalog/datasets/base-adresse-91/exports/csv?lang=fr&timezone=Europe%2FBerlin&use_labels=true&delimiter=%3B"; // https://data.iledefrance.fr/explore/dataset/base-adresse-91/information/
    private static final String VAL_DE_MARNE_URL = "https://data.iledefrance.fr/api/explore/v2.1/catalog/datasets/base-adresse-94/exports/csv?lang=fr&timezone=Europe%2FBerlin&use_labels=true&delimiter=%3B"; // https://data.iledefrance.fr/explore/dataset/base-adresse-94/information/
    private static final String HAUTS_DE_SEINE_URL = "https://data.iledefrance.fr/api/explore/v2.1/catalog/datasets/base-adresse-92/exports/csv?lang=fr&timezone=Europe%2FBerlin&use_labels=true&delimiter=%3B"; // https://data.iledefrance.fr/explore/dataset/base-adresse-92/information/
    private static final String SEINE_SAINT_DENIS_URL = "https://data.iledefrance.fr/api/explore/v2.1/catalog/datasets/base-dadresses-nationale-ouverte-bano-seine-saint-denis/exports/csv?lang=fr&timezone=Europe%2FBerlin&use_labels=true&delimiter=%3B"; // https://data.iledefrance.fr/explore/dataset/base-dadresses-nationale-ouverte-bano-seine-saint-denis/information/
    private static final String[] LIENS = { VAL_DOISE_URL, YVELINES_URL, PARIS_URL, SEINE_ET_MARNE_URL, ESSONNE_URL,
            VAL_DE_MARNE_URL, HAUTS_DE_SEINE_URL, SEINE_SAINT_DENIS_URL };

    private static final String CSV_PATH = "src/main/resources/fr/u_paris/gla/tuktuk/AddressIDF.csv";
   
    private static AddressData addresses=new AddressData();

    /**
     * Add the address in the line to the list
     * 
     * @param line     The array of String containing the address to add
     * @param adresses The list of addresses
     */
    private static void addAddress(String[] line, ArrayList<String[]> adresses) {
        if (line.length == 9) { // spécifiquement pour la seine saint denis car le csv n'a pas le même format
            String[] tmp = { line[1], line[2], line[4].split("'")[1], line[6], line[7] }; // numéro rue ville latitude
                                                                                          // longitude
            adresses.add(tmp);
        } else {
            String[] tmp = { line[2] + line[3], line[4], line[7], line[13], line[12] }; // numéro rue ville latitude
                                                                                        // longitude
            adresses.add(tmp);
        }
    }
    
    
  

    /**
     * Get the GPS coordinates of an address
     * 
     * @param address The address to get the coords for. Must be formed in the
     *                following way: number,street,city (number is optional)
     * @return An array containing the latitude in the first position and the
     *         longitude in the second
     * @exception UnknownAddressException if the address doesn't exist in
     *                                    AddressIDF.csv
     */
    public static double[] getCoordsFromAddress(String address) throws Exception {

        String[] split = address.split(",");
        String number = "";
        String street = "";
        String city = "";
        String latitude = "";
        String longitude = "";

        if (split.length == 3) {
            number = split[0].toLowerCase();
            street = split[1].toLowerCase();
            city = split[2].toLowerCase();
        } else {
            street = split[0].toLowerCase();
            city = split[1].toLowerCase();
        }

        System.out.println("Looking for " + number + " " + street + " " + city);
        
        try {
        	Path p = Paths.get(CSV_PATH);
            Reader reader = Files.newBufferedReader(p);
            CSVParser parser = new CSVParserBuilder().withSeparator(';').withIgnoreQuotations(true).build();
            CSVReader csvReader = new CSVReaderBuilder(reader).withCSVParser(parser).build();
            List<String[]> l = csvReader.readAll();
            Iterator<String[]> it=l.iterator();
            it.next();
            if (number.equals("")) {
            	for (String[] s : l) {
            		if (s[1].toLowerCase().equals(street) && s[2].toLowerCase().equals(city)) {
            			latitude = s[3];
            			longitude = s[4];
            			break;
            		}
            	}
            } else {
            	for (String[] s : l) {
            		if (s[0].toLowerCase().equals(number) && s[1].toLowerCase().equals(street)
            				&& s[2].toLowerCase().equals(city)) {
            			latitude = s[3];
            			longitude = s[4];
            			break;
            		}
            	}
            }	
                
               csvReader.close();
         } catch (Exception e) {
        	 System.out.println("error while reading csv");
         }

        if (latitude.equals(longitude) && latitude.equals("")) {
            throw new UnknownAddressException(address);
        }
        System.out.println("fini le premier");

        double[] coords = { Double.parseDouble(latitude), Double.parseDouble(longitude) };
        return coords;
    }
    
    
    public static double[] getCoordsFromAddress2(String address)throws Exception {
    	
    	String[] split = address.split(",");
        String number = "";
        String street = "";
        String city = "";
        String latitude = "";
        String longitude = "";

        if (split.length == 3) {
            number = split[0].toLowerCase();
            street = split[1].toLowerCase();
            city = split[2].toLowerCase();
        } else {
            street = split[0].toLowerCase();
            city = split[1].toLowerCase();
        }
    	if(addresses==null) {
    		addresses=new AddressData();
    		try {
    			Path p = Paths.get(CSV_PATH);
                Reader reader = Files.newBufferedReader(p);
                CSVParser parser = new CSVParserBuilder().withSeparator(';').withIgnoreQuotations(true).build();
                CSVReader csvReader = new CSVReaderBuilder(reader).withCSVParser(parser).build();
                List<String[]> l = csvReader.readAll();
                System.out.println(l.size());
                for(int i=1;i<l.size();i++) {
                	addresses.addAddress(l.get(i));
                	System.out.println(i);
                }
                csvReader.close();
    		}catch(Exception e) {
    			System.out.println("error while reading csv");
    			e.printStackTrace();
    		}
    	}
    	
    	Optional<Coordinate> res= addresses.getCoordination(city, street, number);
    	 if (res.isEmpty()) {
             throw new UnknownAddressException(address);
         }
    	 return new double []{res.get().latitude,res.get().longitude};
    }

    /**
     * Extracts all addresses in IDF into a single CSV file
     * 
     * @param destination The path to the destination file
     * @throws IOException
     */
    public static void extractAddresses(String destination) throws IOException, URISyntaxException {

        File f = new File(destination);
        boolean doFetch = true;
        if (f.exists()) {
            System.out.println("Address file already exists. Fetch anyway? (y/n)");
            String answer = "";
            Scanner scanner = new Scanner(System.in);
            while (answer == "") {
                answer = scanner.nextLine();
                if (!(answer.equals("y")) && !(answer.equals("n"))) {
                    System.out.println("Incorrect answer. Please input y or n");
                    answer = "";
                }
            }
            scanner.close();
            if (answer.equals("n")) {
                doFetch = false;
            }
        }

        if (doFetch) {
            System.out.println("Fetching all addresses. This might take several minutes...");

            ArrayList<String[]> adresses = new ArrayList<>(); // numéro rue ville latitude longitude
            String[] header = { "numéro", "rue", "ville", "latitude", "longitude" }; // en-tête du CSV
            adresses.add(header);

            try {
                for (String departementURL : LIENS) {
                    System.out.println("Fetching " + departementURL + "...");
                    CSVTools.readCSVFromURL(departementURL,
                            (String[] line) -> addAddress(line, adresses));

                }
            } catch (IOException e) {
                LOGGER.log(Level.SEVERE, "Error while reading the line paths", e);
            }

            /*
             * try { //test avec uniquement Paris
             * System.out.println("Fetching "+PARIS_URL+"...");
             * CSVTools.readCSVFromURL(PARIS_URL,
             * (String[] line) -> addAdresse(line,adresses));
             * 
             * } catch (IOException e) {
             * LOGGER.log(Level.SEVERE, "Error while reading the line paths", e);
             * }
             */

            /*
             * try {
             * System.out.println("Sorting..."); // trié par nom de rue, puis numéro dans la
             * rue, puis par ville
             * Collections.sort(adresses,
             * new Comparator<String[]>() {
             * public int compare(String[] strings, String[] otherStrings) {
             * return strings[2].compareTo(otherStrings[2]);
             * }
             * });
             * Collections.sort(adresses,
             * new Comparator<String[]>() {
             * public int compare(String[] strings, String[] otherStrings) {
             * return strings[0].compareTo(otherStrings[0]);
             * }
             * });
             * Collections.sort(adresses,
             * new Comparator<String[]>() {
             * public int compare(String[] strings, String[] otherStrings) {
             * return strings[1].compareTo(otherStrings[1]);
             * }
             * });
             * } catch (Exception e) {
             * System.out.println("exception lors du sort");
             * }
             */

            Iterator<String[]> it = adresses.iterator();

            try {
                System.out.println("Writing into CSV...");
                CSVTools.writeCSVToFile(CSV_PATH, Stream.iterate(it.next(), t -> it.hasNext(), t -> it.next()));
            } catch (IOException e) {
                LOGGER.log(Level.SEVERE, e,
                        () -> MessageFormat.format("Could not write in file {0}", /* args[0] */CSV_PATH));
            }

        }

        System.out.println("Done");
    }

    public record Address(String name, double longitude, double latitude) {}

    /**
     * Returns a list of address suggestions based on the prefix provided by the
     * input
     *
     * @param prefix input
     * @return list of address suggestions
     * @throws IOException if error occurs while reading the CSV file
     */
    public static List<Address> getAddressSuggestions(String prefix, int count) throws IOException {
        List<Address> suggestions = new ArrayList<>();

        // Formatte 
        String formattedPrefix = AddressFormatter.formatAddress(prefix).toLowerCase();

        try (Reader reader = Files.newBufferedReader(Paths.get(CSV_PATH))) {
            CSVParser parser = new CSVParserBuilder().withSeparator(';').withIgnoreQuotations(true).build();
            CSVReader csvReader = new CSVReaderBuilder(reader).withCSVParser(parser).build();

            // Read the CSV file line by line :
            String[] row;
            while ((row = csvReader.readNext()) != null) {
                if (Thread.interrupted()) return List.of();

                if(row.length<5) continue;
                String number = row[0].trim().toLowerCase();
                String street = row[1].trim().toLowerCase();
                String city = row[2].trim().toLowerCase();

                // Format the address for the input
                String formattedAddress = (number.isEmpty() ? "" : number + ",") + street + "," + city;

                // Verify if the address starts with the prefix
                if (formattedAddress.startsWith(formattedPrefix)) {
                    double latitude = Double.parseDouble(row[3].trim());
                    double longitude = Double.parseDouble(row[4].trim());

                    suggestions.add(new Address(formattedAddress, longitude, latitude));
                    if (suggestions.size() >= count) return suggestions;
                }
            }
        } catch (IOException e) {
            System.err.println("Error while reading csv file " + e.getMessage());
            throw e;
        } catch (CsvValidationException e) {
            e.printStackTrace();
        }

        return suggestions;
    }
    public static void main(String[] args) throws IOException, URISyntaxException {
        extractAddresses(CSV_PATH);
        try {
            double[] coords = getCoordsFromAddress2("5a,église Saint-Léger,Morainvilliers");
            // "5a";"église Saint-Léger";"Morainvilliers";"48.935137";"1.943736"
            System.out.println(coords[0] + ";" + coords[1]);

            double[] coords2 = getCoordsFromAddress2("6,avenue louis luc,choisy-le-roi");
            // "6";"Avenue Louis Luc";"Choisy-le-Roi";"48.760416";"2.414764"
            System.out.println(coords2[0] + ";" + coords2[1]);
        } catch (Exception e) {
            System.err.println("The address doesn't exist");
        }
    }

}
