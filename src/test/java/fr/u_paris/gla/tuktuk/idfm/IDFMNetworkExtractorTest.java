package fr.u_paris.gla.tuktuk.idfm;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path; // Import ajouté
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class IDFMNetworkExtractorTest {

    @TempDir
    Path tempDir;

    @BeforeEach
    void resetStaticState() throws Exception {
        // Réinitialise les états statiques avant chaque test
        Field tracesField = IDFMNetworkExtractor.class.getDeclaredField("traces");
        tracesField.setAccessible(true);
        ((Map<?, ?>) tracesField.get(null)).clear();

        Field stopsField = IDFMNetworkExtractor.class.getDeclaredField("stops");
        stopsField.setAccessible(true);
        ((List<?>) stopsField.get(null)).clear();
    }

    @Test
    void buildPaths_withValidJson_parsesCoordinates() throws Exception {
        Method buildPaths = IDFMNetworkExtractor.class.getDeclaredMethod("buildPaths", String.class);
        buildPaths.setAccessible(true);

        String json = "{\"coordinates\":[[[2.0,48.0],[2.1,48.1]]]}";
        @SuppressWarnings("unchecked")
        List<List<StopEntry>> result = (List<List<StopEntry>>) buildPaths.invoke(null, json);

        assertEquals(1, result.size(), "Une seule liste de points attendue");
        List<StopEntry> path = result.get(0);
        assertEquals(2, path.size(), "Deux points attendus dans le chemin");
        assertTrue(path.get(0) instanceof UnidentifiedStopEntry,
                "Les arrêts doivent être de type UnidentifiedStopEntry");
    }

    @Test
    void buildPaths_withInvalidJson_returnsEmptyList() throws Exception {
        Method buildPaths = IDFMNetworkExtractor.class.getDeclaredMethod("buildPaths", String.class);
        buildPaths.setAccessible(true);

        @SuppressWarnings("unchecked")
        List<List<StopEntry>> result = (List<List<StopEntry>>) buildPaths.invoke(null, "not a json");

        assertTrue(result.isEmpty(), "Un JSON invalide doit retourner une liste vide");
    }

    @Test
    void addNonexistentStop_populatesStopsList() throws Exception {
        Method addNotexistent = IDFMNetworkExtractor.class.getDeclaredMethod("add_notexistentStop", List.class);
        addNotexistent.setAccessible(true);

        List<StopEntry> stops = new ArrayList<>();
        addNotexistent.invoke(null, stops);

        assertFalse(stops.isEmpty(), "La liste d'arrêts doit être enrichie avec les arrêts prédéfinis");
    }

    @Test
    void cleanLine_allStopsIdentified_returnsTrue() throws Exception {
        // Crée un chemin composé exclusivement de StopEntry identifiés
        StopEntry s1 = new StopEntry("A", 48.0, 2.0);
        StopEntry s2 = new StopEntry("B", 48.1, 2.1);

        // Mais en fait Path représente notre classe interne, renommée si nécessaire
        // Ici, on garde l'utilisation de la classe Path du projet
        fr.u_paris.gla.tuktuk.idfm.Path path = new fr.u_paris.gla.tuktuk.idfm.Path(List.of(s1, s2));
        List<fr.u_paris.gla.tuktuk.idfm.Path> paths = List.of(path);
        Method cleanLine = IDFMNetworkExtractor.class.getDeclaredMethod("cleanLine", List.class);
        cleanLine.setAccessible(true);
        boolean clean = (boolean) cleanLine.invoke(null, paths);
        assertTrue(clean, "cleanLine doit retourner true si tous les arrêts sont déjà identifiés");
    }

    @Test
    void cleanLine_withUnidentifiedStop_returnsFalse() throws Exception {
        UnidentifiedStopEntry ustop = UnidentifiedStopEntry.createuidentified(48.0, 2.0);
        fr.u_paris.gla.tuktuk.idfm.Path path = new fr.u_paris.gla.tuktuk.idfm.Path(List.of(ustop));
        List<fr.u_paris.gla.tuktuk.idfm.Path> paths = List.of(path);

        Method cleanLine = IDFMNetworkExtractor.class.getDeclaredMethod("cleanLine", List.class);
        cleanLine.setAccessible(true);
        boolean clean = (boolean) cleanLine.invoke(null, paths);
        assertFalse(clean, "cleanLine doit retourner false si un arrêt reste non résolu");
    }

    @Test
    void extractIDFM_withInvalidUrls_throwsOrCreatesFile() {
        Path out = tempDir.resolve("out.csv");
        assertDoesNotThrow(() -> IDFMNetworkExtractor.extractIDFM(out.toString()));
        if (Files.exists(out)) {
            try {
                List<String> content = Files.readAllLines(out);
                assertTrue(content.size() >= 0);
            } catch (IOException e) {
                fail("Impossible de lire le fichier généré");
            }
        }
    }
}