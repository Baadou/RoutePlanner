package fr.u_paris.gla.tuktuk.mvc;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.jxmapviewer.JXMapViewer;
import org.jxmapviewer.painter.Painter;
import org.jxmapviewer.viewer.GeoPosition;

import fr.u_paris.gla.tuktuk.idfm.StopEntry;
import fr.u_paris.gla.tuktuk.io.NetworkFormat;
import fr.u_paris.gla.tuktuk.idfm.Itinerary;
import fr.u_paris.gla.tuktuk.idfm.Itinerary.Edge;
import fr.u_paris.gla.tuktuk.idfm.Itinerary.PathState;

public class PathDrawing implements Painter<JXMapViewer> {
    private List<GeoPosition> position;
    private List<PathState> stopsList;
    private String start;
    private String end;
    private Itinerary itinerary;
    // private Map<String, TraceEntry> traces = IDFMNetworkExtractor.getTraces();

    public PathDrawing(List<GeoPosition> position, List<PathState> stopsList, String start, String end) {
        this.position = new ArrayList<GeoPosition>(position);
        this.stopsList = new ArrayList<PathState>(stopsList);
        this.start = start;
        this.end = end;
        this.itinerary = Model.getItinerary();
    }

    @Override
    public void paint(Graphics2D g, JXMapViewer map, int width, int height) {
        g = (Graphics2D) g.create();
        // Partie visible de la carte
        Rectangle rect = map.getViewportBounds();
        // Ajustement des coordonées pour afficher correctement
        g.translate(-rect.x, -rect.y);
        g.setColor(Color.BLACK);
        g.setStroke(new BasicStroke(3));
        drawRoute(g, map);
        drawStop(g, map, stopsList);
        g.dispose();
    }

    /**
     * Draws a line representing routes between each station of the path
     * 
     * @param g
     * @param map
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
     * Draws a dot on the map on each station of the path
     * 
     * @param g
     * @param map
     */
    private void drawStop(Graphics2D g, JXMapViewer map, List<PathState> stopsList) {
        int zoom = map.getZoom();
        for (int i = 0; i < position.size(); i++) {
            // Convertit les coordonnées géographiques en pixels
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
            // Afficher le nom de l'arrêt
            if (i != 0 && i != position.size() - 1) {
                if (zoom < 6) {
                    g.setColor(Color.BLACK);
                    g.drawString(stopsList.get(i).stop.lname, x + 10, y);
                }
            }
        }
    }
}