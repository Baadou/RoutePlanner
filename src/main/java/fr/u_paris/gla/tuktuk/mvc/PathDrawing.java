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
import fr.u_paris.gla.tuktuk.idfm.Itinerary;
import fr.u_paris.gla.tuktuk.idfm.Itinerary.Edge;

public class PathDrawing implements Painter<JXMapViewer>{
    private List<GeoPosition> position;
    private List<StopEntry> stopsList;
    private String start;
    private String end;
    private Itinerary itinerary;
    //private Map<String, TraceEntry> traces = IDFMNetworkExtractor.getTraces();

    public PathDrawing(List<GeoPosition> position, List<StopEntry> stopsList, String start, String end) {
        this.position = new ArrayList<GeoPosition>(position);
        this.stopsList = new ArrayList<StopEntry>(stopsList);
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
        drawStop(g,map,stopsList);
        g.dispose();
    }


    /**
     * Draws a line representing routes between each station of the path
     * @param g
     * @param map
     */
    private void drawRoute(Graphics2D g, JXMapViewer map){
        StopEntry currentStop = stopsList.get(0);
        StopEntry nextStop = stopsList.get(0);
        Map<StopEntry, List<Edge>> adjencyList = itinerary.getAdjencyList();
        int lastX = 0;
        int lastY = 0;
        boolean first = true;
        for (int i = 0; i < position.size(); i++) {
            // convertit les coordonnées géographique en pixels
            Point2D pt = map.getTileFactory().geoToPixel(position.get(i), map.getZoom());
            int x = (int) pt.getX(); 
            int y = (int) pt.getY() ;

            g.setStroke(new BasicStroke(5)); 
            if (first){
                first = false;
            } else if (i < position.size()-1) {
                currentStop = stopsList.get(i);
                nextStop = stopsList.get(i+1);
                List<Edge> edges = adjencyList.get(currentStop);
                for (Edge edge : edges) {
                   if (edge.destination.lname.equals(nextStop.lname) && edge.destination.longitude == nextStop.longitude && edge.destination.latitude == nextStop.latitude) {
                        if(edge.info.color.equals("")) {
                            g.setColor(Color.BLACK);
                        } else {
                            g.setColor(Color.decode("#"+edge.info.color));
                        }
                        break;
                    }
                }
                g.drawLine(lastX, lastY, x, y);
            } else {
                currentStop = stopsList.get(i);
                List<Edge> edges = adjencyList.get(currentStop);
                if (edges == null){
                    g.setColor(Color.BLACK);
                }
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
    private void drawStop(Graphics2D g, JXMapViewer map, List<StopEntry> stopsList){ 
        int zoom = map.getZoom();
        for (int i = 0; i < position.size(); i++) {
            // Convertit les coordonnées géographiques en pixels
            Point2D pt = map.getTileFactory().geoToPixel(position.get(i), map.getZoom());
            int x = (int) pt.getX();
            int y = (int) pt.getY();

            // Dessiner un point à chaque arrêt
            g.setColor(Color.BLACK);
            if(i == 0 || i == position.size()-1) { g.fillOval(x-5, y-5, 10, 10); }
            else if(zoom < 6) { g.fillOval(x-5, y-5, 10, 10); } 

            // Afficher le nom de l'arrêt de départ et d'arrivée
            g.setFont(g.getFont().deriveFont(14f).deriveFont(java.awt.Font.BOLD));
            if(i==0) { 
                g.setColor(Color.BLUE);
                g.drawString(start, x + 10, y);
            }
            if(i==position.size()-1) { 
                g.setColor(Color.RED);
                g.drawString(end, x + 10, y);
            }
            // Afficher le nom de l'arrêt
            if (i != 0 && i != position.size()-1) {
                if (zoom < 6) {
                    g.setColor(Color.BLACK);
                    g.drawString(stopsList.get(i).lname, x + 10, y); 
                }
            }
        }
    }
}