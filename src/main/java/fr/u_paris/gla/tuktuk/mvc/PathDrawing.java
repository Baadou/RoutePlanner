package fr.u_paris.gla.tuktuk.mvc;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.List;

import org.jxmapviewer.JXMapViewer;
import org.jxmapviewer.painter.Painter;
import org.jxmapviewer.viewer.GeoPosition;

import fr.u_paris.gla.tuktuk.idfm.Itinerary.PathState;

/**
 * Trace et affiche un itinéraire sur une carte JXMapViewer.
 * Dessine la ligne de parcours et les arrêts correspondants,
 * en utilisant la couleur de chaque segment et des étiquettes pour
 * le début et la fin.
 */
public class PathDrawing implements Painter<JXMapViewer> {
    private List<GeoPosition> position;
    private List<PathState> stopsList;
    private String start;
    private String end;

    /**
     * Crée un objet capable de dessiner un itinéraire.
     *
     * @param position  liste des positions géographiques du parcours
     * @param stopsList liste des états d'arrêt (PathState) correspondant à chaque
     *                  position
     * @param start     étiquette du point de départ
     * @param end       étiquette du point d'arrivée
     */
    public PathDrawing(List<GeoPosition> position, List<PathState> stopsList, String start, String end) {
        this.position = new ArrayList<GeoPosition>(position);
        this.stopsList = new ArrayList<PathState>(stopsList);
        this.start = start;
        this.end = end;
    }

    /**
     * Méthode appelée pour peindre sur le composant JXMapViewer.
     * Elle ajuste la translation, dessine le trajet et les arrêts.
     *
     * @param g      contexte graphique
     * @param map    composant JXMapViewer sur lequel dessiner
     * @param width  largeur de la zone de dessin
     * @param height hauteur de la zone de dessin
     */
    @Override
    public void paint(Graphics2D g, JXMapViewer map, int width, int height) {
        g = (Graphics2D) g.create();
        // Partie visible de la carte
        Rectangle rect = map.getViewportBounds();
        // Ajustement des coordonnées pour affichage correct
        g.translate(-rect.x, -rect.y);
        g.setColor(Color.BLACK);
        g.setStroke(new BasicStroke(3));
        drawRoute(g, map);
        drawStop(g, map, stopsList);
        g.dispose();
    }

    /**
     * Dessine les segments reliant chaque arrêt du parcours,
     * en utilisant la couleur associée à chaque mode de transport.
     *
     * @param g   contexte graphique
     * @param map composant JXMapViewer pour conversion coordonnées→pixels
     */
    private void drawRoute(Graphics2D g, JXMapViewer map) {
        if (stopsList == null || stopsList.size() < 2)
            return;

        g.setStroke(new BasicStroke(5));
        int lastX = 0;
        int lastY = 0;
        boolean first = true;

        for (int i = 0; i < stopsList.size(); i++) {
            PathState pathState = stopsList.get(i);
            Point2D pt = map.getTileFactory().geoToPixel(position.get(i), map.getZoom());
            int x = (int) pt.getX();
            int y = (int) pt.getY();

            if (first) {
                first = false;
            } else {
                if (pathState.transport.type.equals("MARCHE")) {
                    g.setColor(Color.BLACK);
                } else {
                    g.setColor(Color.decode("#" + pathState.transport.color));
                }
                g.drawLine(lastX, lastY, x, y);
            }

            lastX = x;
            lastY = y;
        }
    }

    /**
     * Dessine un point pour chaque arrêt et affiche les étiquettes
     * du début, de la fin et, en mode zoom élevé, des arrêts intermédiaires.
     *
     * @param g         contexte graphique
     * @param map       composant JXMapViewer pour conversion coordonnées→pixels
     * @param stopsList liste des états d'arrêt (PathState) du parcours
     */
    private void drawStop(Graphics2D g, JXMapViewer map, List<PathState> stopsList) {
        int zoom = map.getZoom();
        for (int i = 0; i < position.size(); i++) {
            Point2D pt = map.getTileFactory().geoToPixel(position.get(i), map.getZoom());
            int x = (int) pt.getX();
            int y = (int) pt.getY();

            // Dessiner un point à chaque arrêt
            g.setColor(Color.BLACK);
            if (i == 0 || i == position.size() - 1) {
                g.fillOval(x - 5, y - 5, 10, 10);
            } else if (zoom < 6) {
                g.fillOval(x - 5, y - 5, 10, 10);
            }

            // Afficher le nom de l'arrêt de départ et d'arrivée
            g.setFont(g.getFont().deriveFont(14f).deriveFont(java.awt.Font.BOLD));
            if (i == 0) {
                g.setColor(Color.BLUE);
                g.drawString(start, x + 10, y);
            }
            if (i == position.size() - 1) {
                g.setColor(Color.RED);
                g.drawString(end, x + 10, y);
            }
            // Afficher le nom des arrêts intermédiaires si zoom faible
            if (i != 0 && i != position.size() - 1) {
                if (zoom < 6) {
                    g.setColor(Color.BLACK);
                    g.drawString(stopsList.get(i).stop.lname, x + 10, y);
                }
            }
        }
    }
}
