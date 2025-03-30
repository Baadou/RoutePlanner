package fr.u_paris.gla.tuktuk;

import java.io.IOException;
import java.io.InputStream;
import java.io.PrintStream;
import java.util.List;
import java.util.Properties;
import java.util.Scanner;

import javax.swing.SwingUtilities;

import fr.u_paris.gla.tuktuk.idfm.IDFAddressManager;
import fr.u_paris.gla.tuktuk.idfm.IDFMNetworkExtractor;
import fr.u_paris.gla.tuktuk.idfm.Itinerary;
import fr.u_paris.gla.tuktuk.idfm.OpenRouteService;
import fr.u_paris.gla.tuktuk.idfm.StopEntry;
import fr.u_paris.gla.tuktuk.mvc.Controller;
import fr.u_paris.gla.tuktuk.mvc.Model;
import fr.u_paris.gla.tuktuk.mvc.ViewImpl;

/** Simple application model.
 *
 * @author Emmanuel Bigeon */
public class App {
    /**
     * 
     */
    private static final String UNSPECIFIED = "Unspecified";         //$NON-NLS-1$

    /** Application entry point.
     *
     * @param args launching arguments */
    public static void main(String[] args) {
        if (args.length > 0) {
            for (String string : args) {
                if ("--info".equals(string)) { //$NON-NLS-1$
                    printAppInfos(System.out);
                    return;
                }
                if ("--gui".equals(string)) { //$NON-NLS-1$
                    showGui();
                }
                if ("--term".equals(string)) {
                    runTerminal();
                    return;
                }
            }
        }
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

    /** Shows the application GUI. */
    public static void showGui() {
        SwingUtilities.invokeLater(() -> new Controller(new ViewImpl(), new Model()));
    }
}
