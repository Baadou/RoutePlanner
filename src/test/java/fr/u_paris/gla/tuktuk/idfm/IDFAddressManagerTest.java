package fr.u_paris.gla.tuktuk.idfm;

import org.junit.jupiter.api.*;
import java.io.*;
import java.nio.file.*;
import static org.junit.jupiter.api.Assertions.*;

public class IDFAddressManagerTest {

    private static final String TEST_CSV_PATH = "src/test/resources/fr/u_paris/gla/tuktuk/test_addresses.csv";

    @BeforeAll
    public static void setupCSVFile() throws IOException {
        Files.createDirectories(Paths.get("src/test/resources/fr/u_paris/gla/tuktuk"));
        try (BufferedWriter writer = Files.newBufferedWriter(Paths.get(TEST_CSV_PATH))) {
            writer.write("numéro;rue;ville;longitude;latitude\n");
            writer.write("6;avenue louis luc;choisy-le-roi;2.414764;48.760416\n");
            writer.write(";église Saint-Léger;Morainvilliers;1.943736;48.935137\n");
        }
    }

    @Test
    public void testCoordsFoundWithNumber() throws Exception {
        String[] coords = IDFAddressManager.getCoordsFromAddress("6,avenue louis luc,choisy-le-roi");
        assertEquals("2.414764", coords[0]);
        assertEquals("48.760416", coords[1]);
    }

    @Test
    public void testCoordsFoundWithoutNumber() throws Exception {
        String[] coords = IDFAddressManager.getCoordsFromAddress("église Saint-Léger,Morainvilliers");
        assertEquals("1.943736", coords[0]);
        assertEquals("48.935137", coords[1]);
    }

    @Test
    public void testUnknownAddressThrows() {
        assertThrows(UnknownAddressException.class, () -> {
            IDFAddressManager.getCoordsFromAddress("404,Rue Inconnue,Paris");
        });
    }

    @AfterAll
    public static void cleanup() throws IOException {
        Files.deleteIfExists(Paths.get(TEST_CSV_PATH));
    }
}
