package fr.u_paris.gla.tuktuk.idfm;

import org.junit.jupiter.api.*;
import java.io.*;
import java.nio.file.*;
import static org.junit.jupiter.api.Assertions.*;
/* 
public class IDFAddressManagerTest {

    private static final String TEST_CSV_PATH = "src/test/resources/fr/u_paris/gla/tuktuk/test_addresses.csv";

    @BeforeAll
    public static void setupCSVFile() throws IOException {
        Files.createDirectories(Paths.get("src/test/resources/fr/u_paris/gla/tuktuk"));
        try (BufferedWriter writer = Files.newBufferedWriter(Paths.get(TEST_CSV_PATH))) {
            writer.write("numéro;rue;ville;longitude;latitude\n");
            writer.write("6;avenue louis luc;choisy-le-roi;48.760416;2.414764\n");
            writer.write(";église Saint-Léger;Morainvilliers;48.935137;1.943736\n");
        }
    }

    @Test
    public void testCoordsFoundWithNumber() throws Exception {
        double[] coords = IDFAddressManager.getCoordsFromAddress("6,avenue louis luc,choisy-le-roi");
        assertEquals(48.760416, coords[0]);
        assertEquals(2.414764, coords[1]);
    }

    @Test
    public void testCoordsFoundWithoutNumber() throws Exception {
        double[] coords = IDFAddressManager.getCoordsFromAddress("église Saint-Léger,Morainvilliers");
        assertEquals(48.927839, coords[0]);
        assertEquals(1.934508, coords[1]);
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
}*/
