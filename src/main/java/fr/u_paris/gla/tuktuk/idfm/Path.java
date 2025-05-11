package fr.u_paris.gla.tuktuk.idfm;

import java.time.Duration;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.logging.Logger;

import fr.u_paris.gla.tuktuk.idfm.TraceEntry.TraceType;
import fr.u_paris.gla.tuktuk.io.NetworkFormat;
import fr.u_paris.gla.tuktuk.utils.GPS;

/**
 * Représente un chemin composé d'une séquence d'arrêts ({@link StopEntry}).
 * Fournit des méthodes pour :
 * 
 * - Accéder et modifier les arrêts du chemin.
 * - Nettoyer les doublons consécutifs.
 * - Détecter la présence de boucles.
 * - Itérer sur les arrêts.
 * - Calculer la durée totale de déplacement selon un type de transport.
 * - Gérer une table d'horaires des passages.
 * 
 */
public class Path implements Iterable<StopEntry> {

	private static final Logger logger = Logger.getLogger(TraceEntry.class.getName());

	/** Liste ordonnée des arrêts du chemin. */
	private List<StopEntry> stops = new ArrayList<>();

	/** Durée totale calculée du déplacement (cache). */
	private Duration totalTravelTime = null;

	/** Liste des durées de chaque segment (cache). */
	private List<Duration> travelDurations = null;

	/** Table des horaires de passage pour chaque itinéraire possible. */
	private List<List<LocalTime>> timeTable = null;

	/**
	 * Construit un chemin à partir d'une liste d'arrêts.
	 *
	 * @param l liste des {@link StopEntry} formant le chemin (non nulle)
	 * @throws NullPointerException si la liste fournie est nulle
	 */
	public Path(List<StopEntry> l) {
		this.stops = Objects.requireNonNull(new ArrayList<>(l), "La liste de stops ne peut pas être nulle");
	}

	/**
	 * Retourne l'arrêt à la position spécifiée.
	 *
	 * @param index position de l'arrêt dans le chemin (0-based)
	 * @return l'{@link StopEntry} à cet index, ou {@code null} si l'index est hors
	 *         limites
	 */
	public StopEntry getStop(int index) {
		if (index < stops.size())
			return stops.get(index);
		return null;
	}

	/**
	 * Définit l'arrêt à la position spécifiée.
	 *
	 * @param index position de l'arrêt à remplacer (0-based)
	 * @param s     {@link StopEntry} à insérer (non nulle)
	 */
	public void setStop(int index, StopEntry s) {
		if (index < stops.size() && s != null) {
			stops.set(index, s);
		} else {
			logger.warning("Impossible de définir l'arrêt : index invalide ou StopEntry null");
		}
	}

	/**
	 * Supprime les doublons consécutifs dans la liste des arrêts.
	 * Chaque occurrence d'arrêt identique au précédent est retirée.
	 */
	public void clean() {
		StopEntry last = null;
		List<StopEntry> cleanned = new ArrayList<>();
		for (StopEntry s : stops) {
			if (!s.equals(last)) {
				cleanned.add(s);
			} else {
				logger.info("[CLEAN] doublon consécutif supprimé dans path " + s.lname);
			}
			last = s;
		}
		stops.clear();
		stops = cleanned;
	}

	/**
	 * Indique si le chemin contient une boucle (même arrêt rencontré plusieurs
	 * fois).
	 *
	 * @return {@code true} s'il existe un arrêt dupliqué, {@code false} sinon
	 */
	public boolean hasLoop() {
		Set<StopEntry> vus = new HashSet<>();
		for (StopEntry d : this.stops) {
			if (!vus.add(d)) {
				return true;
			}
		}
		return false;
	}

	/**
	 * Renvoie un itérateur sur les arrêts du chemin.
	 *
	 * @return {@link Iterator} de {@link StopEntry}
	 */
	@Override
	public Iterator<StopEntry> iterator() {
		return stops.iterator();
	}

	/**
	 * Retourne le nombre d'arrêts dans le chemin.
	 *
	 * @return taille de la liste d'arrêts
	 */
	public int getSize() {
		return stops.size();
	}

	/**
	 * Fournit une représentation textuelle du chemin sous la forme
	 * "stop1->stop2->...".
	 *
	 * @return chaîne décrivant la séquence d'arrêts
	 */
	@Override
	public String toString() {
		String p = "";
		for (int i = 0; i < stops.size(); i++) {
			if (i == 0) {
				p += stops.get(i);
			} else {
				p += "->" + stops.get(i);
			}
		}
		return p;
	}

	/**
	 * Initialise une nouvelle entrée de table des horaires à partir de l'heure
	 * de premier passage.
	 *
	 * @param firstPassing {@link LocalTime} du premier passage au premier arrêt
	 */
	public void setTime(LocalTime firstPassing) {
		if (timeTable == null) {
			timeTable = new ArrayList<>();
		}
		ArrayList<LocalTime> times = new ArrayList<>();
		for (int i = 0; i < stops.size(); i++) {
			times.add(LocalTime.of(0, 0, 0));
		}
		times.set(0, firstPassing);
		for (int i = 1; i < stops.size(); i++) {
			Duration travelDuration = this.travelDurations.get(i - 1);
			times.set(i, times.get(i - 1).plusSeconds(travelDuration.getSeconds()));
		}
		timeTable.add(times);
	}

	/**
	 * Calcule et retourne la durée totale du déplacement pour ce chemin selon
	 * le type de transport fourni. Le résultat est mis en cache.
	 *
	 * @param type type de transport ({@link TraceType})
	 * @return durée totale parcourue sous forme de {@link Duration}
	 */
	public Duration getTotalTraveledTime(TraceType type) {
		if (totalTravelTime == null) {
			if (travelDurations == null) {
				travelDurations = new ArrayList<>();
				for (int i = 1; i < stops.size(); i++) {
					StopEntry prec = stops.get(i - 1);
					StopEntry current = stops.get(i);
					double distance = GPS.distance(
							prec.latitude, prec.longitude,
							current.latitude, current.longitude);
					long travelDurationSeconds = NetworkFormat
							.estimateTravelSeconds(distance, type.toString());
					travelDurations.add(Duration.ofSeconds(travelDurationSeconds));
				}
			}
			totalTravelTime = Duration.ofSeconds(0);
			for (Duration d : travelDurations) {
				totalTravelTime = totalTravelTime.plus(d);
			}
		}
		return totalTravelTime;
	}

	/**
	 * Retourne la première table des horaires calculée (liste d'horaires pour
	 * chaque arrêt).
	 *
	 * @return nouvelle liste de {@link LocalTime} correspondant à l'itinéraire
	 */
	public List<LocalTime> getTimeTable() {
		return new ArrayList<>(this.timeTable.get(0));
	}

	/**
	 * Met à jour les bifurcations de chaque arrêt en appelant
	 * {@code setNextStop} sur chaque {@link StopEntry}.
	 *
	 * @param t instance de {@link TraceEntry} utilisée pour la configuration
	 */
	public void setBiffucation(TraceEntry t) {
		for (int i = 1; i < stops.size(); i++) {
			stops.get(i - 1).setNextStop(stops.get(i), this, t);
		}
	}

	/**
	 * Retourne la liste complète des arrêts formant le chemin.
	 *
	 * @return nouvelle liste de {@link StopEntry}
	 */
	public List<StopEntry> getPath() {
		return new ArrayList<>(this.stops);
	}

}
