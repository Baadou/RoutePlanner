package fr.u_paris.gla.tuktuk.mvc;

import static org.junit.jupiter.api.Assertions.*;

import java.awt.Container;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import javax.swing.JWindow;
import javax.swing.JPanel;

import org.junit.jupiter.api.Test;

import fr.u_paris.gla.tuktuk.idfm.StopEntry;

class CompletableTextFieldTest {

    @Test
    void testOnModified_andPopupVisibility() throws Exception {
        CompletableTextField field = new CompletableTextField();
        // Récupérer le popup interne
        Field popupField = CompletableTextField.class.getDeclaredField("popup");
        popupField.setAccessible(true);
        JWindow popup = (JWindow) popupField.get(field);

        // initialement invisible
        assertFalse(popup.isVisible(), "Popup ne doit pas être visible initialement");

        AtomicInteger count = new AtomicInteger();
        AtomicReference<String> last = new AtomicReference<>();
        field.onModified(text -> {
            count.incrementAndGet();
            last.set(text);
        });

        // saisie non vide déclenche callback et affiche popup
        field.setText("hello");
        assertTrue(count.get() > 0, "Callback doit être appelé au moins une fois");
        assertEquals("hello", last.get(), "Le dernier texte reçu doit être 'hello'");
        assertTrue(popup.isVisible(), "Popup doit être visible après saisie non vide");

        // saisie vide déclenche callback et cache popup
        count.set(0);
        last.set(null);
        field.setText("");
        assertTrue(count.get() > 0, "Callback doit être appelé pour texte vide");
        assertEquals("", last.get(), "Le dernier texte reçu doit être vide");
        assertFalse(popup.isVisible(), "Popup ne doit pas être visible après saisie vide");
    }

    @Test
    void testSetCompletions_andClick() throws Exception {
        CompletableTextField field = new CompletableTextField();
        // Récupérer le popup et son conteneur
        Field popupField = CompletableTextField.class.getDeclaredField("popup");
        popupField.setAccessible(true);
        JWindow popup = (JWindow) popupField.get(field);
        Container container = popup.getContentPane();

        // Préparer deux suggestions : adresse et station
        Suggestion address = new Suggestion(Suggestion.Type.ADDRESS, null, "ma-addr", null, null);
        StopEntry stop = new StopEntry("StationX", 48.0, 2.0);
        Suggestion station = new Suggestion(Suggestion.Type.STATION, stop, "ma-station", "5", "bus");
        List<Suggestion> list = Arrays.asList(address, station);

        field.setCompletions(list);
        assertEquals(2, container.getComponentCount(), "Il doit y avoir 2 panels dans le popup");

        // Récupérer le JPanel de la station (index 1)
        JPanel panelStation = (JPanel) container.getComponent(1);

        // Construire un MouseEvent de clic
        MouseEvent click = new MouseEvent(panelStation, MouseEvent.MOUSE_CLICKED,
                System.currentTimeMillis(), 0, 1, 1, 1, false);

        // Parcourir tous les MouseListeners et leur envoyer le click
        for (MouseListener ml : panelStation.getMouseListeners()) {
            ml.mouseClicked(click);
        }

        // Vérifier que le champ a bien été mis à jour
        assertEquals("ma-station | 5", field.getText(),
                "Le texte doit être 'ma-station | 5'");
        // Et que le popup se cache
        assertFalse(popup.isVisible(), "Popup doit être caché après le clic");
    }
}
