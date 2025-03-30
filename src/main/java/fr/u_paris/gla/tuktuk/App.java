package fr.u_paris.gla.tuktuk;

import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.PrintStream;
import java.util.List;
import java.util.Properties;
import java.util.Scanner;

import javax.imageio.ImageIO;
import javax.swing.ImageIcon;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.WindowConstants;

import fr.u_paris.gla.tuktuk.idfm.*;

/**
 * Simple application model.
 *
 * @author Emmanuel Bigeon
 */
public class App {
    /**
     * 
     */
    private static final String UNSPECIFIED = "Unspecified"; //$NON-NLS-1$
    /** The logo image name. */
    private static final String LOGO_NAME = "uparis_logo_rvb.png"; //$NON-NLS-1$
    /** Image height. */
    private static final int HEIGHT = 256;
    /** Image width. */
    private static final int WIDTH = HEIGHT;

    /**
     * Resizes an image.
     *
     * @param src source image
     * @param w   width
     * @param h   height
     * @return the resized image
     */
    private static Image getScaledImage(Image src, int w, int h) {
        BufferedImage resizedImg = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2d = resizedImg.createGraphics();
        g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2d.drawImage(src, 0, 0, w, h, null);
        g2d.dispose();
        return resizedImg;
    }

    /**
     * Application entry point.
     *
     * @param args launching arguments
     */
    public static void main(String[] args) {
        if (args.length > 0) {
            for (String string : args) {
                if ("--info".equals(string)) { //$NON-NLS-1$
                    printAppInfos(System.out);
                    return;
                }
                if ("--gui".equals(string)) { //$NON-NLS-1$
                    showLogo();
                }
                if ("--term".equals(string)) {
                    runTerminal();
                    return;
                }
            }
        }
    }

    /** @param out */
    public static void printAppInfos(PrintStream out) {
        Properties props = readApplicationProperties();

        out.println("Application: " + props.getProperty("app.name", UNSPECIFIED)); //$NON-NLS-1$ //$NON-NLS-2$
        out.println("Version: " + props.getProperty("app.version", UNSPECIFIED)); //$NON-NLS-1$ //$NON-NLS-2$
        out.println("By: " + props.getProperty("app.team", UNSPECIFIED)); //$NON-NLS-1$ //$NON-NLS-2$
    }

    private static Properties readApplicationProperties() {
        Properties props = new Properties();
        try (InputStream is = App.class.getResourceAsStream("application.properties")) { //$NON-NLS-1$
            props.load(is);
        } catch (IOException e) {
            throw new RuntimeException("Unable to read application informations", e); //$NON-NLS-1$
        }
        return props;
    }

    /** Shows the logo in an image. */
    public static void showLogo() {
        Properties props = readApplicationProperties();

        JFrame frame = new JFrame(props.getProperty("app.name")); //$NON-NLS-1$
        frame.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);

        JLabel container = new JLabel();

        try (InputStream is = App.class.getResourceAsStream(LOGO_NAME)) {
            if (is == null) {
                container.setText("Image Not Found");
            } else {
                BufferedImage img = ImageIO.read(is);
                ImageIcon icon = new ImageIcon(img);
                ImageIcon resized = new ImageIcon(
                        getScaledImage(icon.getImage(), WIDTH, HEIGHT));

                container.setIcon(resized);
            }
        } catch (IOException e) {
            container.setText("Image Not Read: " + e.getLocalizedMessage());
        }

        frame.getContentPane().add(container);

        frame.pack();
        frame.setVisible(true);
    }

    /*
     * Simulate the software running in terminal
     * 
     */
    private static void runTerminal() {
        System.out.println("Running terminal");
        IDFMNetworkExtractor.extractIDFM("src/main/resources/fr/u_paris/gla/tuktuk/stations.txt");

        Scanner scanner = new Scanner(System.in);
        String startAddress = null;
        String destinationAddress = null;

        while (true) {
            System.out.print("Enter the starting address: ");
            startAddress = scanner.nextLine();
            try {
                IDFAddressManager.getCoordsFromAddress(startAddress);
                break;
            } catch (Exception e) {
                System.err.println("Invalid starting address. Please try again.");
            }
        }

        while (true) {
            System.out.print("Enter the destination address: ");
            destinationAddress = scanner.nextLine();
            try {
                IDFAddressManager.getCoordsFromAddress(destinationAddress);
                break;
            } catch (Exception e) {
                System.err.println("Invalid destination address. Please try again.");
            }
        }

        try {
            double[] startCoords = IDFAddressManager.getCoordsFromAddress(startAddress);
            double[] destinationCoords = IDFAddressManager.getCoordsFromAddress(destinationAddress);

            List<StopEntry> stops = IDFMNetworkExtractor.getAllStops();

            StopEntry startNearestStop = OpenRouteService.findNearestStop(stops, startCoords[0], startCoords[1]);
            StopEntry destinationNearestStop = OpenRouteService.findNearestStop(
                    stops, destinationCoords[0], destinationCoords[1]);

            String walkingPathToStartStop = OpenRouteService.getWalkingPathFromCoordinates(
                    String.valueOf(startCoords[0]), String.valueOf(startCoords[1]),
                    String.valueOf(startNearestStop.longitude), String.valueOf(startNearestStop.latitude));
            String walkingPathToDestination = OpenRouteService.getWalkingPathFromCoordinates(
                    String.valueOf(destinationCoords[0]), String.valueOf(destinationCoords[1]),
                    String.valueOf(destinationNearestStop.longitude), String.valueOf(destinationNearestStop.latitude));

            Itinerary itinerary = new Itinerary();
            itinerary.parseFile("src/main/resources/fr/u_paris/gla/tuktuk/stations.txt", "");

            System.out.println("Walking path to start station: " + walkingPathToStartStop);
            itinerary.printItinerary(startNearestStop.lname, destinationNearestStop.lname);
            System.out.println("Walking path to destination station: " + walkingPathToDestination);
        } catch (Exception e) {
            System.err.println("An error occurred: " + e.getMessage());
        } finally {
            scanner.close();
        }
    

        /*
         * Appel de extractIDFM pour avoir le csv
         * 
         * 
         * 
         * Appel de getCoordsFromAddress pour avoir les coordonnées
         * de départ et d'arrivée
         * 
         * Appel de findNearestStop pour avoir les stations les plus proches du départ
         * et arrivé
         * 
         * Appel de getWalkingPathFromCoordinates entre départ et la station la plus
         * proche
         * 
         * Appel de getWalkingPathFromCoordinates entre arrivé et la station la plus
         * proche
         * 
         * Appel de printItinerary de Itinerary.java pour le
         * chemin entre départ et arrivé
         * 
         * Rajout des partie des trajets à pied dans l'itinéraire
         */
        
        /* 
        IDFMNetworkExtractor.extractIDFM("test.txt");

        Scanner scan = new Scanner(System.in);
        System.out.println("Entrer les corrdonées de départ : ");
        System.out.print("latitude : ");
        String input=scan.nextLine().trim().replace(",", ".");

        double latitude1 = Double.parseDouble(input);
        System.out.println();
        System.out.print("longitude : ");
        input=scan.nextLine().trim().replace(",", ".");
        double longitude1=Double.parseDouble(input);

        System.out.println();

        StopEntry depart =OpenRouteService.findNearestStop(IDFMNetworkExtractor.getAllStops(), latitude1, longitude1);


        System.out.println("Entrer les corrdonées de arrivée : ");
        System.out.print("latitude : ");
        input=scan.nextLine().trim().replace(",", ".");
        double latitude2 =Double.parseDouble(input);
        System.out.println();
        System.out.print("longitude : ");
        input=scan.nextLine().trim().replace(",", ".");
        double longitude2=Double.parseDouble(input);

        System.out.println();


        StopEntry arrive =OpenRouteService.findNearestStop(IDFMNetworkExtractor.getAllStops(), latitude2, longitude2);

        

        /* getWalking path */

        /* 

        String path=OpenRouteService.getWalkingPathFromCoordinates(Double.toString(longitude1), Double.toString(latitude1), Double.toString(depart.longitude), Double.toString(depart.latitude));

        



        String path2=OpenRouteService.getWalkingPathFromCoordinates(Double.toString(arrive.longitude), Double.toString(arrive.latitude),Double.toString(longitude2), Double.toString(latitude2));


        System.out.println("TRAJET À PIED");

        System.out.println(path);

        System.out.println("TRAJET AVEC TRANSPORT COMMUN");
        Itinerary i=new Itinerary();
        i.printItinerary(depart.lname, arrive.lname);

        System.out.println("TRAJET À PIED");
        System.out.println(path2);

        */

        


        


    }


}
