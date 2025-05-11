package fr.u_paris.gla.tuktuk.utils;

import java.io.BufferedReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.net.URISyntaxException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.function.Consumer;
import java.util.stream.Stream;

import com.opencsv.CSVParserBuilder;
import com.opencsv.CSVReader;
import com.opencsv.CSVReaderBuilder;
import com.opencsv.CSVWriterBuilder;
import com.opencsv.ICSVParser;
import com.opencsv.ICSVWriter;
import com.opencsv.exceptions.CsvValidationException;

/**
 * Outils pour la lecture et l'écriture de fichiers CSV.
 * Classe utilitaire ne pouvant pas être instanciée.
 * 
 */
public final class CSVTools {

    /**
     * Constructeur privé pour classe utilitaire.
     */
    private CSVTools() {
        // Classe utilitaire
    }

    /**
     * Lit un fichier CSV accessible via une URL et transmet chaque ligne
     * (après entête) à un consommateur.
     *
     * @param url                 l'URL du fichier CSV à lire
     * @param contentLineConsumer consommateur qui traite chaque ligne lue
     * @throws IOException        en cas d'erreur d'entrée/sortie lors de la lecture
     * @throws URISyntaxException si l'URL fournie n'est pas une URI valide
     */
    public static void readCSVFromURL(String url, Consumer<String[]> contentLineConsumer)
            throws IOException, URISyntaxException {
        ICSVParser parser = new CSVParserBuilder().withSeparator(';').build();
        try (InputStream is = new URI(url).toURL().openStream();
                Reader reader = new BufferedReader(
                        new InputStreamReader(is, StandardCharsets.UTF_8))) {
            CSVReaderBuilder csvBuilder = new CSVReaderBuilder(reader)
                    .withCSVParser(parser);
            try (CSVReader csv = csvBuilder.build()) {
                String[] line = csv.readNextSilently(); // élimine l'entête
                while (csv.peek() != null) {
                    line = csv.readNext();
                    contentLineConsumer.accept(line);
                }
            }
        } catch (CsvValidationException e) {
            throw new IOException("Fichier CSV invalide", e);
        }
    }

    /**
     * Écrit un flux de lignes CSV dans un fichier local en respectant le
     * séparateur ';'.
     *
     * @param filename            chemin du fichier de sortie
     * @param contentLineConsumer flux de tableaux de chaînes représentant
     *                            chacune une ligne CSV à écrire
     * @throws IOException en cas d'erreur d'écriture dans le fichier
     */
    public static void writeCSVToFile(String filename,
            Stream<String[]> contentLineConsumer) throws IOException {
        try (FileWriter writer = new FileWriter(filename, StandardCharsets.UTF_8)) {
            CSVWriterBuilder wBuilder = new CSVWriterBuilder(writer).withSeparator(';');
            try (ICSVWriter csv = wBuilder.build()) {
                contentLineConsumer.forEachOrdered(csv::writeNext);
            }
        }
    }

}
