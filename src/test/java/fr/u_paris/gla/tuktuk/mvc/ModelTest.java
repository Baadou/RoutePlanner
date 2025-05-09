package fr.u_paris.gla.tuktuk.mvc;

import static org.junit.jupiter.api.Assertions.*;

import java.beans.PropertyChangeEvent;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ModelTest {

    private Model model;
    private List<PropertyChangeEvent> events;

    @BeforeEach
    void setUp() {
        model = new Model();
        events = new ArrayList<>();
        // On enregistre TOUS les changements de propriétés dans la liste `events`
        model.addPropertyChangeListener(events::add);
    }

    @Test
    void updateStartInput_nonexistentPrefix_firesEmptyStartCompletions() {
        model.updateStartInput("xxx___inexistant");
        assertEquals(1, events.size(), "Un seul événement attendu");
        PropertyChangeEvent evt = events.get(0);
        assertEquals(Controller.START_COMPLETIONS_PROPERTY, evt.getPropertyName());
        assertTrue(((List<?>) evt.getNewValue()).isEmpty(),
                "Les complétions doivent être vides pour le préfixe inexistant");
    }

    @Test
    void updateEndInput_nonexistentPrefix_firesEmptyEndCompletions() {
        model.updateEndInput("yyy___inexistant");
        assertEquals(1, events.size(), "Un seul événement attendu");
        PropertyChangeEvent evt = events.get(0);
        assertEquals(Controller.END_COMPLETIONS_PROPERTY, evt.getPropertyName());
        assertTrue(((List<?>) evt.getNewValue()).isEmpty(),
                "Les complétions doivent être vides pour le préfixe inexistant");
    }

    @Test
    void updatePath_invalidInputs_firesLoadingPathAndLoadingFalse() {
        model.updatePath("station inconnue", "adresse inconnue");
        // On s'attend à 3 événements :
        // 1) LOADING_PROPERTY → true
        // 2) PATH_PROPERTY → liste de listes vide
        // 3) LOADING_PROPERTY → false
        assertEquals(3, events.size(), "Trois événements doivent avoir été émis");

        // 1) Loading true
        PropertyChangeEvent e1 = events.get(0);
        assertEquals(Controller.LOADING_PROPERTY, e1.getPropertyName());
        assertTrue((Boolean) e1.getNewValue(), "Chargement doit débuter (true)");

        // 2) Path empty
        PropertyChangeEvent e2 = events.get(1);
        assertEquals(Controller.PATH_PROPERTY, e2.getPropertyName());
        @SuppressWarnings("unchecked")
        List<List<?>> paths = (List<List<?>>) e2.getNewValue();
        assertTrue(paths.isEmpty(), "Aucun chemin ne doit être trouvé");

        // 3) Loading false
        PropertyChangeEvent e3 = events.get(2);
        assertEquals(Controller.LOADING_PROPERTY, e3.getPropertyName());
        assertFalse((Boolean) e3.getNewValue(), "Chargement doit se terminer (false)");
    }
}
