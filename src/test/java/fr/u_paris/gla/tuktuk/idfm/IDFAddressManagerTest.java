package fr.u_paris.gla.tuktuk.idfm;

import static org.junit.jupiter.api.Assertions.*;

import java.io.ByteArrayInputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class IDFAddressManagerTest {

    @TempDir
    Path tempDir;

    @BeforeEach
    void resetStaticState() throws Exception {
        // Réinitialiser le cache d'adresses statique si nécessaire
        Field addressesField = IDFAddressManager.class.getDeclaredField("addresses");
        addressesField.setAccessible(true);
        // Réinstancier l'objet AddressData
        addressesField.set(null, new AddressData());
        // Restaurer l'entrée standard
        System.setIn(System.in);
    }

    @Test
    void addAddress_lineLengthNine_addsExpectedFields() throws Exception {
        Method addAddress = IDFAddressManager.class.getDeclaredMethod("addAddress", String[].class, ArrayList.class);
        addAddress.setAccessible(true);

        String[] line = new String[9];
        line[1] = "1"; // numéro
        line[2] = "RueTest"; // rue
        line[4] = "'VilleTest'"; // ville entourée de quotes
        line[6] = "48.0"; // latitude
        line[7] = "2.0"; // longitude
        ArrayList<String[]> list = new ArrayList<>();

        addAddress.invoke(null, line, list);
        assertFalse(list.isEmpty(), "La liste d'adresses ne doit pas être vide");
        String[] added = list.get(0);
        assertArrayEquals(new String[] { "1", "RueTest", "VilleTest", "48.0", "2.0" }, added,
                "Les champs extraits doivent correspondre au format attendu");
    }

    @Test
    void addAddress_otherLength_addsExpectedFields() throws Exception {
        Method addAddress = IDFAddressManager.class.getDeclaredMethod("addAddress", String[].class, ArrayList.class);
        addAddress.setAccessible(true);

        // Simuler un CSV standard (length != 9)
        String[] line = new String[14];
        line[2] = "1";
        line[3] = "RueTest";
        line[4] = "VilleTest";
        line[7] = "48.0";
        line[13] = "2.0";
        line[12] = "2.0"; // pour inverser lat/lon test
        ArrayList<String[]> list = new ArrayList<>();

        addAddress.invoke(null, line, list);
        assertFalse(list.isEmpty());
        String[] added = list.get(0);
        assertArrayEquals(new String[] { "1RueTest", "VilleTest", "48.0", "2.0", "2.0" }, added);
    }

    @Test
    void getCoordsFromHashMap_empty_returnsEmptyOptional() {
        Optional<double[]> res = IDFAddressManager.getCoordsFromHashMap("city", "street", "number");
        assertTrue(res.isEmpty(), "Sans préremplissage, la recherche doit retourner empty");
    }

    @Test
    void getCoordsFromAddress_notFound_throwsUnknownAddressException() {
        assertThrows(UnknownAddressException.class,
                () -> IDFAddressManager.getCoordsFromAddress("NoNumber,NoStreet,NoCity"));
    }

    @Test
    void extractAddresses_fileExistsAndUserAnswersNo_doesNotFetchOrOverwrite() throws Exception {
        Path dest = tempDir.resolve("addresses.csv");
        // Créer un fichier existant avec contenu initial
        String original = "header\nline1";
        Files.writeString(dest, original);

        // Simuler la saisie utilisateur 'n'
        ByteArrayInputStream in = new ByteArrayInputStream("n\n".getBytes());
        System.setIn(in);

        // Appel de la méthode
        IDFAddressManager.extractAddresses(dest.toString());

        // Vérifier que le contenu n'a pas changé
        String after = Files.readString(dest);
        assertEquals(original, after, "Le fichier existant ne doit pas être modifié lorsque l'utilisateur répond 'n'");
    }

    @Test
    void getAddressSuggestions_returnsMatches() throws Exception {
        // Préparer le CSV à l'emplacement attendu
        String csvLink = "src/test/resources/fr/u_paris/gla/tuktuk/test_stations.csv";
        Path csvPath = Path.of(csvLink);
        Files.createDirectories(csvPath.getParent());
        List<String> lines = List.of(
                "\"numéro\";\"rue\";\"ville\";\"latitude\";\"longitude\"",
                "\"1\";\"RueA\";\"CityX\";\"48.1\";\"2.1\"",
                "\"2\";\"RueB\";\"CityY\";\"49.0\";\"1.0\"");

        Files.write(csvPath, lines, StandardCharsets.UTF_8);

        // Appeler et vérifier
        List<String> suggestions = IDFAddressManager.getAddressSuggestions("1,RueA,CityX", csvLink);
        assertEquals(1, suggestions.size());
        assertEquals("1 RueA_CityX_(48.1,2.1)", suggestions.get(0));
    }

}
