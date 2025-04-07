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

public class PathDrawing implements Painter<JXMapViewer>{
    private List<GeoPosition> position;

    public PathDrawing(List<GeoPosition> position){
        this.position = new ArrayList<GeoPosition>(position);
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
        drawStop(g,map);
        g.dispose();
    }

    /**
     * Draws a line representing routes between each station of the path
     * @param g
     * @param map
     */
    private void drawRoute(Graphics2D g, JXMapViewer map){
        int lastX = 0;
        int lastY = 0;
        boolean first = true;
        for (GeoPosition gp : position){
            // convertit les coordonnées géographique en pixels
            Point2D pt = map.getTileFactory().geoToPixel(gp, map.getZoom());
            int x = (int) pt.getX(); 
            int y = (int) pt.getY() ;

            if (first){
                first = false;
            } else {
                g.drawLine(lastX, lastY, x, y);
            }
            lastX = x;
            lastY = y;
        }
    }

    /**
     * Draws a dot on the map on each station of the path
     * @param g
     * @param map
     */
    private void drawStop(Graphics2D g, JXMapViewer map) {
        for (GeoPosition gp : position) {
            // Convertit les coordonnées géographiques en pixels
            Point2D pt = map.getTileFactory().geoToPixel(gp, map.getZoom());
            int x = (int) pt.getX();
            int y = (int) pt.getY();

            // Dessiner un rpoint à chaque arrêt
            g.fillOval(x-5, y-5, 10, 10); 
        }
    }
}