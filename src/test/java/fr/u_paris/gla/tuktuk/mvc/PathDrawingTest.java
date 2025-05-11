package fr.u_paris.gla.tuktuk.mvc;

import static org.junit.jupiter.api.Assertions.*;

import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.List;

import org.jxmapviewer.JXMapViewer;
import org.jxmapviewer.OSMTileFactoryInfo;
import org.jxmapviewer.viewer.DefaultTileFactory;
import org.jxmapviewer.viewer.GeoPosition;
import org.jxmapviewer.viewer.TileFactoryInfo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import fr.u_paris.gla.tuktuk.idfm.Itinerary;
import fr.u_paris.gla.tuktuk.idfm.StopEntry;

class PathDrawingTest {
    private JXMapViewer map;

    @BeforeEach
    void setUp() {
        map = new JXMapViewer();
        TileFactoryInfo info = new OSMTileFactoryInfo();
        DefaultTileFactory tf = new DefaultTileFactory(info);
        map.setTileFactory(tf);
        map.setZoom(2);
        map.setBounds(new Rectangle(0, 0, 200, 200));
    }

    @Test
    void testPaintEmptyLists_doesNotThrow() {
        PathDrawing pd = new PathDrawing(List.of(), List.of(), "départ", "arrivée");
        BufferedImage img = new BufferedImage(200, 200, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        assertDoesNotThrow(() -> pd.paint(g, map, 200, 200),
                "paint() ne doit pas lancer d'exception sur listes vides");
    }

    @Test
    void testPaint_twoStops_doesNotThrow() {
        StopEntry A = new StopEntry("A", 48.0, 2.0);
        StopEntry B = new StopEntry("B", 48.1, 2.1);
        Itinerary.TransportInfo ti = new Itinerary.TransportInfo("L1", "BUS", "000000");
        Itinerary.PathState s1 = new Itinerary.PathState(A, 0, 0, ti, null, null, 0, 0, 0f);
        Itinerary.PathState s2 = new Itinerary.PathState(B, 60, 0, ti, s1, A, 1, 0, 0.1f);

        List<GeoPosition> positions = List.of(
                new GeoPosition(A.latitude, A.longitude),
                new GeoPosition(B.latitude, B.longitude));
        List<Itinerary.PathState> stops = List.of(s1, s2);

        PathDrawing pd = new PathDrawing(positions, stops, "départA", "arrivéeB");
        BufferedImage img = new BufferedImage(200, 200, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        assertDoesNotThrow(() -> pd.paint(g, map, 200, 200),
                "paint() ne doit pas lancer d'exception pour deux arrêts");
    }
}
