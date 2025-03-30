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
import fr.u_paris.gla.tuktuk.utils.GPS;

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
        Scanner scanner = new Scanner(System.in);
        String dataFilePath = "src/main/resources/fr/u_paris/gla/tuktuk/stations.txt";

        System.out.print("Voulez-vous télécharger les données IDFM ? (o/n) : ");
        String input = scanner.nextLine().trim().toLowerCase();
        if (input.equals("o")) {
            IDFMNetworkExtractor.extractIDFM(dataFilePath);
        } else {
            System.out.println("Utilisation des données locales existantes.");
        }

        System.out.println("\nChargement des arrêts...");
        Itinerary itinerary = new Itinerary();
        itinerary.parseFile(dataFilePath, "");
        List<StopEntry> stops = itinerary.getAllStops();
        System.out.println("\nNombre d'arrêts chargés : " + stops.size());

        boolean continuer = true;

        while (continuer) {
            System.out.println("\nEntrez vos adresses ou tapez \"exit\" pour quitter.");

            System.out.print("Adresse de départ : ");
            String startAddress = scanner.nextLine().trim();
            if (startAddress.equalsIgnoreCase("exit"))
                break;

            System.out.print("Adresse d'arrivée : ");
            String destinationAddress = scanner.nextLine().trim();
            if (destinationAddress.equalsIgnoreCase("exit"))
                break;

            if (startAddress.equalsIgnoreCase(destinationAddress)) {
                System.out.println("Les adresses sont identiques. Veuillez entrer deux adresses différentes.");
                continue;
            }

            try {
                double[] startCoords = IDFAddressManager.getCoordsFromAddress(startAddress);
                double[] endCoords = IDFAddressManager.getCoordsFromAddress(destinationAddress);

                System.out.println("Coordonnées de départ : " + startCoords[0] + ", " + startCoords[1]);
                System.out.println("Coordonnées d'arrivée : " + endCoords[0] + ", " + endCoords[1]);

                StopEntry startStop = OpenRouteService.findNearestStop(stops, startCoords[0], startCoords[1]);
                StopEntry endStop = OpenRouteService.findNearestStop(stops, endCoords[0], endCoords[1]);

                System.out.println("Arrêt proche du départ : " + startStop.lname + " (" + startStop.latitude + ", "
                        + startStop.longitude + ")");
                System.out.println("Arrêt proche de l'arrivée : " + endStop.lname + " (" + endStop.latitude + ", "
                        + endStop.longitude + ")");

                double walkingDistance = GPS.distance(
                        startCoords[0], startCoords[1],
                        endCoords[0], endCoords[1]);
                System.out.printf("Distance à pied directe entre les adresses : %.2f km\n", walkingDistance);

                double distanceToNearestStart = GPS.distance(
                        startCoords[0], startCoords[1],
                        startStop.latitude, startStop.longitude);

                double distanceToNearestEnd = GPS.distance(
                        endCoords[0], endCoords[1],
                        endStop.latitude, endStop.longitude);

                System.out.printf("Arrêt proche du départ : %s (à %.2f km)\n", startStop.lname, distanceToNearestStart);
                System.out.printf("Arrêt proche de l'arrivée : %s (à %.2f km)\n", endStop.lname, distanceToNearestEnd);

                double totalWalkToStops = distanceToNearestStart + distanceToNearestEnd;

                if (walkingDistance <= totalWalkToStops) {
                    System.out.println("\nIl est plus rapide de marcher directement jusqu'à la destination.");
                    System.out.print("Souhaitez-vous quand même utiliser les transports en commun ? (o/n) : ");
                    String choix = scanner.nextLine().trim().toLowerCase();
                    if (!choix.equals("o")) {
                        System.out.println("Trajet à pied recommandé. Fin du calcul.");
                        continue;
                    }
                }

                System.out.println("\nCalcul de l'itinéraire avec les transports...");
                itinerary.printItinerary(startStop.lname, endStop.lname);

            } catch (Exception e) {
                System.err.println("Erreur lors du traitement de la requête : " + e.getMessage());
            }
        }

        System.out.println("Programme terminé.");
        scanner.close();
    }

}
