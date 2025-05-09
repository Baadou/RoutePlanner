package fr.u_paris.gla.tuktuk;

import static org.junit.jupiter.api.Assertions.*;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AppTest {

    private PrintStream originalOut;
    private ByteArrayOutputStream baos;

    @BeforeEach
    void setUp() {
        // Sauvegarde System.out et le remplace par un buffer
        originalOut = System.out;
        baos = new ByteArrayOutputStream();
        System.setOut(new PrintStream(baos));
    }

    @AfterEach
    void tearDown() {
        // Restaure System.out
        System.setOut(originalOut);
    }

    @Test
    void testPrintAppInfos_outputsThreeLines() {
        // Appelle directement la méthode
        App.printAppInfos(System.out);
        String output = baos.toString().trim();

        // On doit avoir 3 lignes
        String[] lines = output.split("\\R");
        assertEquals(3, lines.length, "printAppInfos doit imprimer exactement 3 lignes");

        assertTrue(lines[0].startsWith("Application:"), "Ligne 1 doit commencer par 'Application:'");
        assertTrue(lines[1].startsWith("Version:"), "Ligne 2 doit commencer par 'Version:'");
        assertTrue(lines[2].startsWith("By:"), "Ligne 3 doit commencer par 'By:'");
    }

    @Test
    void testMain_infoArgument_invokesPrintAppInfosAndExits() {
        // Appelle main avec l'argument --info
        App.main(new String[] { "--info" });

        String output = baos.toString().trim();
        // Comme main doit retourner après --info, on vérifie les mêmes préfixes
        assertTrue(output.startsWith("Application:"),
                "main --info doit commencer par 'Application:'");
        assertTrue(output.contains("Version:"),
                "main --info doit contenir 'Version:'");
        assertTrue(output.contains("By:"),
                "main --info doit contenir 'By:'");
    }
}
