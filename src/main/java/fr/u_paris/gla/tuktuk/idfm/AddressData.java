package fr.u_paris.gla.tuktuk.idfm;

import java.util.HashMap;
import java.util.Optional;

/**
 * Représente une structure de données pour stocker et récupérer des coordonnées
 * géographiques associées à des adresses (ville, rue, numéro).
 */
public class AddressData {

	/** Index de chaque colonnes pour le tableau de données d’adresse. */
	private static final int INDEX_NUMERO = 0;
	private static final int INDEX_RUE = 1;
	private static final int INDEX_VILLE = 2;
	private static final int INDEX_LATITUDE = 3;
	private static final int INDEX_LONGITUDE = 4;

	/**
	 * Map associant un nom de ville à un objet Rue contenant ses numéros et
	 * coordonnées.
	 */
	private HashMap<String, Rue> adresses;

	/**
	 * Initialise une nouvelle instance de AddressData.
	 */
	public AddressData() {
		adresses = new HashMap<>();
	}

	/**
	 * Structure interne représentant un ensemble de coordonnées pour un même
	 * numéro.
	 */
	private static class Numero {
		/** Map associant un numéro (chaîne) à ses coordonnées. */
		private HashMap<String, Coordinate> coordinates = new HashMap<>();

		/**
		 * Ajoute les coordonnées pour un numéro donné si elles n’ont pas déjà été
		 * enregistrées.
		 *
		 * @param numero le numéro de rue (chaîne)
		 * @param lat    la latitude
		 * @param longi  la longitude
		 */
		public void addNewCoordinates(String numero, double lat, double longi) {
			if (coordinates.containsKey(numero))
				return;
			coordinates.put(numero, new Coordinate(lat, longi));
		}

		/**
		 * Obtient les coordonnées associées à un numéro, si elles existent.
		 *
		 * @param numero le numéro de rue
		 * @return un Optional contenant les coordonnées si présentes, sinon vide
		 */
		public Optional<Coordinate> getCoordinates(String numero) {
			return Optional.ofNullable(coordinates.get(numero));
		}
	}

	/**
	 * Structure interne représentant un ensemble de numéros pour une même rue.
	 */
	private static class Rue {
		/** Map associant un nom de numéro à son objet Numero. */
		private HashMap<String, Numero> numeros = new HashMap<>();

		/**
		 * Ajoute de nouvelles coordonnées pour un couple (rue, numéro).
		 *
		 * @param name   nom de la rue
		 * @param numero le numéro de rue
		 * @param lat    la latitude
		 * @param longi  la longitude
		 */
		public void addNewCoordinates(String name, String numero, double lat, double longi) {
			Numero nb = numeros.computeIfAbsent(name, k -> new Numero());
			nb.addNewCoordinates(numero, lat, longi);
		}

		/**
		 * Recherche les coordonnées pour un couple (rue, numéro).
		 *
		 * @param name   nom de la rue
		 * @param numero le numéro de rue
		 * @return un Optional contenant les coordonnées si trouvées, sinon vide
		 */
		public Optional<Coordinate> getCoordinates(String name, String numero) {
			Numero nb = numeros.get(name);
			return (nb == null) ? Optional.empty() : nb.getCoordinates(numero);
		}
	}

	/**
	 * Représente une coordonnée géographique (latitude, longitude).
	 */
	public static class Coordinate {
		/** Latitude. */
		public final double latitude;
		/** Longitude. */
		public final double longitude;

		/**
		 * Crée une nouvelle instance de Coordinate.
		 *
		 * @param lat   la latitude
		 * @param longi la longitude
		 */
		public Coordinate(double lat, double longi) {
			this.latitude = lat;
			this.longitude = longi;
		}
	}

	/**
	 * Ajoute une adresse complète (ville, rue, numéro, latitude, longitude)
	 * à la structure.
	 * <p>
	 * Convertit tous les champs en minuscules puis enregistre les coordonnées.
	 *
	 * @param line tableau de chaînes de caractères contenant, dans l'ordre :
	 *             numéro, rue, ville, latitude, longitude
	 */
	public void addAddress(String[] line) {
		for (int i = 0; i < line.length; i++) {
			line[i] = line[i].toLowerCase();
		}
		Rue rues = adresses.computeIfAbsent(line[INDEX_VILLE], k -> new Rue());
		rues.addNewCoordinates(line[INDEX_RUE],
				line[INDEX_NUMERO],
				Double.parseDouble(line[INDEX_LATITUDE]),
				Double.parseDouble(line[INDEX_LONGITUDE]));
	}

	/**
	 * Recherche les coordonnées pour une adresse donnée.
	 *
	 * @param ville  le nom de la ville
	 * @param rue    le nom de la rue
	 * @param numero le numéro de la rue
	 * @return un Optional contenant les coordonnées si trouvées, sinon vide
	 */
	public Optional<Coordinate> getCoordination(String ville, String rue, String numero) {
		System.out.println(ville + " " + rue + " " + numero);
		Rue rues = adresses.get(ville.toLowerCase());
		return (rues == null)
				? Optional.empty()
				: rues.getCoordinates(rue.toLowerCase(), numero.toLowerCase());
	}
}
