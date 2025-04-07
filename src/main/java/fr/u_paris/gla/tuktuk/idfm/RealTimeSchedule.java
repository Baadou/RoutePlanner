package fr.u_paris.gla.tuktuk.idfm;



import java.io.BufferedReader;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

public class RealTimeSchedule {
    public static void main(String[] args) {
        String apiKey = "aT4o3sqjIPwORdhMQ3CEYiDb9ZOUNp1G"; 
        String urlLink = "https://prim.iledefrance-mobilites.fr/marketplace/estimated-timetable?LineRef=STIF%3ALine%3A%3AC01384%3A";

        try {
            // Création de l'URL et connexion
            URL url = new URL(urlLink);
            HttpURLConnection connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("GET");
            connection.setRequestProperty("Accept", "application/json");
            connection.setRequestProperty("apikey", apiKey);

            // Vérification du code réponse
            int responseCode = connection.getResponseCode();
            System.out.println("Status: " + responseCode);

            // Lecture de la réponse
            BufferedReader reader = new BufferedReader(new InputStreamReader(connection.getInputStream()));
            StringBuilder response = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                response.append(line);
            }
            reader.close();

            // Affichage de la réponse
            System.out.println(response.toString());

            // Écriture de la réponse dans un fichier
            try (FileOutputStream fos = new FileOutputStream("test.json")) {
                fos.write(response.toString().getBytes());
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}