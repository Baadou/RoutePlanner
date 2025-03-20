package fr.u_paris.gla.tuktuk.idfm;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.logging.Level;
import java.util.logging.Logger;

import com.opencsv.CSVParserBuilder;
import com.opencsv.CSVReader;
import com.opencsv.CSVReaderBuilder;
import com.opencsv.CSVWriterBuilder;
import com.opencsv.ICSVParser;
import com.opencsv.ICSVWriter;
import com.opencsv.exceptions.CsvValidationException;

import fr.u_paris.gla.tuktuk.utils.CSVTools;

public class IDFAddressExtractor {

    private static final Logger LOGGER = Logger
            .getLogger(IDFMNetworkExtractor.class.getName());

    private static final String VAL_DOISE_URL = "https://data.iledefrance.fr/api/explore/v2.1/catalog/datasets/base-adresse-95/exports/csv?lang=fr&timezone=Europe%2FBerlin&use_labels=true&delimiter=%3B"; //https://data.iledefrance.fr/explore/dataset/base-adresse-95/information/
    private static final String YVELINES_URL = "https://data.iledefrance.fr/api/explore/v2.1/catalog/datasets/base-adresse-78/exports/csv?lang=fr&timezone=Europe%2FBerlin&use_labels=true&delimiter=%3B"; //https://data.iledefrance.fr/explore/dataset/base-adresse-78/information/
    private static final String PARIS_URL = "https://data.iledefrance.fr/api/explore/v2.1/catalog/datasets/base-dadresses-nationale-ouverte-bano-paris/exports/csv?lang=fr&timezone=Europe%2FBerlin&use_labels=true&delimiter=%3B"; //https://data.iledefrance.fr/explore/dataset/base-dadresses-nationale-ouverte-bano-paris/information/
    private static final String SEINE_ET_MARNE_URL = "https://data.iledefrance.fr/api/explore/v2.1/catalog/datasets/base-adresse-77/exports/csv?lang=fr&timezone=Europe%2FBerlin&use_labels=true&delimiter=%3B"; //https://data.iledefrance.fr/explore/dataset/base-adresse-77/information/
    private static final String ESSONNE_URL = "https://data.iledefrance.fr/api/explore/v2.1/catalog/datasets/base-adresse-91/exports/csv?lang=fr&timezone=Europe%2FBerlin&use_labels=true&delimiter=%3B"; //https://data.iledefrance.fr/explore/dataset/base-adresse-91/information/
    private static final String VAL_DE_MARNE_URL = "https://data.iledefrance.fr/api/explore/v2.1/catalog/datasets/base-adresse-94/exports/csv?lang=fr&timezone=Europe%2FBerlin&use_labels=true&delimiter=%3B"; //https://data.iledefrance.fr/explore/dataset/base-adresse-94/information/
    private static final String HAUTS_DE_SEINE_URL = "https://data.iledefrance.fr/api/explore/v2.1/catalog/datasets/base-adresse-92/exports/csv?lang=fr&timezone=Europe%2FBerlin&use_labels=true&delimiter=%3B"; //https://data.iledefrance.fr/explore/dataset/base-adresse-92/information/
    private static final String SEINE_SAINT_DENIS_URL = "https://data.iledefrance.fr/api/explore/v2.1/catalog/datasets/base-dadresses-nationale-ouverte-bano-seine-saint-denis/exports/csv?lang=fr&timezone=Europe%2FBerlin&use_labels=true&delimiter=%3B"; //https://data.iledefrance.fr/explore/dataset/base-dadresses-nationale-ouverte-bano-seine-saint-denis/information/

    public static void showLine(String[] line) {
        System.out.print(line[2]+line[3]+" "+line[4]+", "+line[7]+", "+line[12]+";"+line[13]);
        System.out.println();
    }

    public static void main(String[] args) throws IOException {

        try {
            CSVTools.readCSVFromURL(VAL_DOISE_URL,
                    (String[] line) -> showLine(line));
        } catch (IOException e) {
            LOGGER.log(Level.SEVERE, "Error while reading the line paths", e);
        }

    }
}
