package fr.u_paris.gla.tuktuk.mvc;

import static org.junit.jupiter.api.Assertions.*;

import java.awt.Color;
import java.awt.event.FocusEvent;
import java.beans.PropertyChangeEvent;
import java.awt.Point;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;

import org.jxmapviewer.JXMapViewer;
import org.jxmapviewer.painter.CompoundPainter;
import org.jxmapviewer.viewer.GeoPosition;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import fr.u_paris.gla.tuktuk.idfm.StopEntry;
import fr.u_paris.gla.tuktuk.mvc.ViewImpl.UpdateHandler;
import fr.u_paris.gla.tuktuk.idfm.Itinerary;

class ViewImplTest {

    private ViewImpl view;

    @BeforeEach
    void setUp() {
        view = new ViewImpl();
    }

    private JTextField getFieldText(String name) throws Exception {
        Field f = ViewImpl.class.getDeclaredField(name);
        f.setAccessible(true);
        return (JTextField) f.get(view);
    }

    private JButton getButton(String name) throws Exception {
        Field f = ViewImpl.class.getDeclaredField(name);
        f.setAccessible(true);
        return (JButton) f.get(view);
    }

    private JLabel getLabel(String name) throws Exception {
        Field f = ViewImpl.class.getDeclaredField(name);
        f.setAccessible(true);
        return (JLabel) f.get(view);
    }

    private JXMapViewer getMapViewer() throws Exception {
        Field f = ViewImpl.class.getDeclaredField("mapViewer");
        f.setAccessible(true);
        return (JXMapViewer) f.get(view);
    }

    @Test
    void startInput_focusGainedAndLostPlaceholderBehavior() throws Exception {
        JTextField start = getFieldText("startInput");
        // Initial placeholder
        assertEquals("Recherche / Départ", start.getText());
        assertEquals(Color.GRAY, start.getForeground());

        // Simuler focusGained
        for (var l : start.getFocusListeners()) {
            l.focusGained(new FocusEvent(start, FocusEvent.FOCUS_GAINED));
        }
        assertEquals("", start.getText());
        assertEquals(Color.BLACK, start.getForeground());

        // Simuler focusLost sur champ vide
        start.setText("");
        for (var l : start.getFocusListeners()) {
            l.focusLost(new FocusEvent(start, FocusEvent.FOCUS_LOST));
        }
        assertEquals("Recherche / Départ", start.getText());
        assertEquals(Color.GRAY, start.getForeground());
    }

    @Test
    void endInput_focusGainedAndLostPlaceholderBehavior() throws Exception {
        JTextField end = getFieldText("endInput");
        assertEquals("Destination", end.getText());
        assertEquals(Color.GRAY, end.getForeground());

        // focusGained
        for (var l : end.getFocusListeners()) {
            l.focusGained(new FocusEvent(end, FocusEvent.FOCUS_GAINED));
        }
        assertEquals("", end.getText());
        assertEquals(Color.BLACK, end.getForeground());

        // focusLost
        end.setText("");
        for (var l : end.getFocusListeners()) {
            l.focusLost(new FocusEvent(end, FocusEvent.FOCUS_LOST));
        }
        assertEquals("Destination", end.getText());
        assertEquals(Color.GRAY, end.getForeground());
    }

    @Test
    void onSubmit_triggersHandlerWithCurrentText() throws Exception {
        // Prépare un handler capturant les valeurs
        AtomicReference<String> fromRef = new AtomicReference<>();
        AtomicReference<String> toRef = new AtomicReference<>();
        view.onSubmit((from, to) -> {
            fromRef.set(from);
            toRef.set(to);
        });

        // Remplir les champs
        JTextField start = getFieldText("startInput");
        JTextField end = getFieldText("endInput");
        start.setText("A");
        end.setText("B");

        // Simuler clic bouton
        JButton submit = getButton("submitButton");
        submit.doClick();

        assertEquals("A", fromRef.get());
        assertEquals("B", toRef.get());
    }

    @Test
    void propertyChange_updatesTravelTimeLabel() throws Exception {
        JLabel timeLabel = getLabel("travelTimeLabel");
        assertEquals("", timeLabel.getText());

        // Envoi d’une propriété de voyage
        PropertyChangeEvent evt = new PropertyChangeEvent(
                this, Controller.TRAVEL_TIME_PROPERTY, null, "12 min 34 s");
        view.propertyChange(evt);

        assertEquals("12 min 34 s", timeLabel.getText());
    }

    @Test
    void resetMap_restoresDefaultZoomAndCenter() throws Exception {
        JXMapViewer map = getMapViewer();
        // modifier état
        map.setZoom(10);
        map.setAddressLocation(new org.jxmapviewer.viewer.GeoPosition(0, 0));

        view.resetMap();

        assertEquals(4, map.getZoom());
        // La position par défaut est 48.8566,2.3522
        var pos = map.getAddressLocation();
        assertEquals(48.8566, pos.getLatitude(), 1e-6);
        assertEquals(2.3522, pos.getLongitude(), 1e-6);
    }

    @Test
    void testPropertyChange_displayAllPathsAndDrawFirstPath() throws Exception {
        // 1) Construire un itinéraire factice A→B
        StopEntry A = new StopEntry("A", 48.0, 2.0);
        StopEntry B = new StopEntry("B", 48.0, 2.0);
        Itinerary.TransportInfo tinfo = new Itinerary.TransportInfo("L1", "BUS", "FFFFFF");
        // état initial (A)
        Itinerary.PathState start = new Itinerary.PathState(A, 0, 0, tinfo, null, null, 0, 0, 0f);
        // état final (B) à 2 min
        Itinerary.PathState end = new Itinerary.PathState(
                B, 120, 0, tinfo, start, A, 2, 0, 0.01f);

        List<List<Itinerary.PathState>> allRoutes = List.of(List.of(start, end));

        // 2) Simuler PROPERTY_CHANGE
        PropertyChangeEvent evt = new PropertyChangeEvent(
                view,
                Controller.PATH_PROPERTY,
                null,
                allRoutes);
        view.propertyChange(evt);

        // 3) Vérifier que le panneau 'path' a été réaffecté
        Field pathField = ViewImpl.class.getDeclaredField("path");
        pathField.setAccessible(true);
        JPanel pathPanel = (JPanel) pathField.get(view);
        assertTrue(pathPanel.getComponentCount() > 0,
                "Le panneau des itinéraires doit contenir au moins une entrée");

        // 4) Vérifier que la carte a un overlayPainter de type CompoundPainter
        JXMapViewer map = getMapViewer();
        assertNotNull(map.getOverlayPainter(), "L'overlay painter doit être non-null");
        assertTrue(map.getOverlayPainter() instanceof CompoundPainter,
                "L'overlay painter doit être un CompoundPainter");
    }

    @Test
    void testDrawPath_directInvocation_setsOverlayPainter() throws Exception {
        // 1) Même construction d'un chemin A→B
        StopEntry A = new StopEntry("A", 48.0, 2.0);
        StopEntry B = new StopEntry("B", 48.0, 2.0);
        Itinerary.TransportInfo tinfo = new Itinerary.TransportInfo("L1", "BUS", "FFFFFF");
        Itinerary.PathState start = new Itinerary.PathState(A, 0, 0, tinfo, null, null, 0, 0, 0f);
        Itinerary.PathState end = new Itinerary.PathState(
                B, 120, 0, tinfo, start, A, 2, 0, 0.01f);

        // 2) Appeler la méthode privée drawPath(List<PathState>) par réflexion
        Method draw = ViewImpl.class.getDeclaredMethod(
                "drawPath", List.class);
        draw.setAccessible(true);
        List<Itinerary.PathState> route = List.of(start, end);
        draw.invoke(view, route);

        // 3) Vérifier l’overlayPainter
        JXMapViewer map = getMapViewer();
        assertNotNull(map.getOverlayPainter(), "Après drawPath, overlayPainter ne doit pas être null");
        assertTrue(map.getOverlayPainter() instanceof CompoundPainter,
                "Après drawPath, overlayPainter doit être un CompoundPainter");
    }

    @Test
    void testClearPath_removesOverlayAndPainter() throws Exception {
        // 1) Pré-remplir un overlay via drawPath
        StopEntry A = new StopEntry("A", 48, 2);
        StopEntry B = new StopEntry("B", 48, 2);
        Itinerary.TransportInfo ti = new Itinerary.TransportInfo("L1", "BUS", "#0000FF");
        Itinerary.PathState start = new Itinerary.PathState(A, 0, 0, ti, null, null, 0, 0, 0f);
        Itinerary.PathState end = new Itinerary.PathState(B, 60, 0, ti, start, A, 1, 0, 0.01f);

        Method drawPath = ViewImpl.class.getDeclaredMethod("drawPath", List.class);
        drawPath.setAccessible(true);
        drawPath.invoke(view, List.of(start, end));

        // Vérifier qu'on a bien un overlay avant clearPath
        JXMapViewer map = getMapViewer();
        assertNotNull(map.getOverlayPainter(), "Overlay doit exister après drawPath");

        Field painterField = ViewImpl.class.getDeclaredField("compoundPainter");
        painterField.setAccessible(true);
        assertNotNull(painterField.get(view), "compoundPainter interne doit être non-nul");

        // 2) Appeler clearPath
        Method clear = ViewImpl.class.getDeclaredMethod("clearPath");
        clear.setAccessible(true);
        clear.invoke(view);

        // 3) Vérifier qu'on a tout nettoyé
        assertNull(map.getOverlayPainter(), "Overlay doit être null après clearPath");
        assertNull(painterField.get(view), "compoundPainter interne doit être null après clearPath");
    }

    @Test
    void testSlowZoom_noOpWhenTargetEqualsCurrent() throws Exception {
        JXMapViewer map = getMapViewer();
        int currentZoom = map.getZoom();
        GeoPosition pos = map.getAddressLocation();
        // Appel slowZoom avec target == currentZoom
        Method slowZoom = ViewImpl.class.getDeclaredMethod(
                "slowZoom", int.class, Point.class, GeoPosition.class);
        slowZoom.setAccessible(true);
        slowZoom.invoke(view, currentZoom, new Point(10, 10), pos);

        // Aucun timer n'a eu le temps d'exécuter quoi que ce soit,
        // on vérifie juste que le zoom reste constant
        assertEquals(currentZoom, map.getZoom(),
                "slowZoom ne doit rien faire si targetZoom == currentZoom");
    }

    @Test
    void testZoomPoint_keepsCenterWhenNoMovement() throws Exception {
        JXMapViewer map = getMapViewer();
        GeoPosition originalCenter = new GeoPosition(12.34, 56.78);
        map.setCenterPosition(originalCenter);
        map.setZoom(5);

        Method zoomPoint = ViewImpl.class.getDeclaredMethod(
                "zoomPoint", int.class, Point.class, GeoPosition.class);
        zoomPoint.setAccessible(true);
        // On passe le même "positionNow" que la position du center
        zoomPoint.invoke(view, 6, new Point(0, 0), originalCenter);

        GeoPosition newCenter = map.getCenterPosition();
        double latDiff = Math.abs(newCenter.getLatitude() - originalCenter.getLatitude());
        double lonDiff = Math.abs(newCenter.getLongitude() - originalCenter.getLongitude());

        assertTrue(latDiff < 0.1,
                "Latitude doit rester quasi-identique (écart=" + latDiff + ")");
        assertTrue(lonDiff < 0.1,
                "Longitude doit rester quasi-identique (écart=" + lonDiff + ")");
    }

    @Test
    void testOnUpdateNetwork_registersListenerOnLoadButton() throws Exception {
        // Avant appel, aucun listener n’est garanti
        JButton loadBtn = getButton("load");
        int before = loadBtn.getActionListeners().length;

        // Définir un handler factice
        UpdateHandler handler = () -> {
            /* rien */ };
        view.onUpdateNetWork(handler);

        int after = loadBtn.getActionListeners().length;
        assertTrue(after > before, "Un ActionListener doit être ajouté au bouton load");
    }
}
