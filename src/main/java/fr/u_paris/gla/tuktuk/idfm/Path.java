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

public class Path implements Iterable<StopEntry> {
	private static final Logger logger = Logger.getLogger(TraceEntry.class.getName());

	private List<StopEntry> stops = new ArrayList<>();
	private Duration totalTravelTime = null;
	private List<Duration> travelDurations = null;
	private List<List<LocalTime>> timeTable = null;

	public Path(List<StopEntry> l) {
		this.stops = Objects.requireNonNull(new ArrayList<>(l), "La liste de stops ne peut pas être nulle");
	}

	/**
	 * getter d'une station à la position index
	 * 
	 * @param index
	 * @return StopEntry
	 * 
	 */
	public StopEntry getStop(int index) {
		if (index < stops.size())
			return stops.get(index);
		return null;
	}

	/**
	 * settter d'une station à la position index
	 * 
	 * @param index
	 * @return StopEntry
	 * 
	 */
	public void setStop(int index, StopEntry s) {
		if (index < stops.size() && s != null) {
			stops.set(index, s);
		} else {
			logger.warning("Impossible de définir l'arrêt : index invalide ou StopEntry null");
		}
	}

	/**
	 * fonction permet de supprmier les doublons consecutifs
	 * 
	 * @param void
	 * @return void
	 * 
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
	 * fonction pour tester s'il existe une loop dans le chemin
	 * 
	 * @param void
	 * @return true si il y a une boucle ,false sinon
	 * 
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
	 * fonction retourne une iterator du chemin
	 * 
	 * @param void
	 * @return Iterator<StopEntry>
	 * 
	 */
	@Override
	public Iterator<StopEntry> iterator() {
		return stops.iterator();
	}

	/**
	 * return la longueur du chemin
	 * 
	 * @return int
	 */

	public int getSize() {
		return stops.size();
	}

	/**
	 * donner une representation textuelle du chemin
	 * 
	 * @return String
	 */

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
	 * fonction va remplir un timetable du chemin
	 * 
	 * @param firstPassing
	 * @param type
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
	 * fonction qui retourne la durée total du chemin
	 * 
	 * @param type
	 * @return
	 */

	public Duration getTotalTraveledTime(TraceType type) {

		if (totalTravelTime == null) {
			if (travelDurations == null) {
				travelDurations = new ArrayList<>();
				for (int i = 1; i < stops.size(); i++) {
					StopEntry prec = stops.get(i - 1);
					StopEntry current = stops.get(i);
					double distance = GPS.distance(prec.latitude, prec.longitude, current.latitude, current.longitude);
					long travelDurationSeconds = NetworkFormat.estimateTravelSeconds(distance,
							type.toString());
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
	 * 
	 * fonction retourne la liste des horaire de depart de tous les chemins
	 * 
	 * @param void
	 * @return List<LocalTime>
	 * 
	 */

	public List<LocalTime> getTimeTable() {
		return new ArrayList<>(this.timeTable.get(0));
	}

	public void setBiffucation(TraceEntry t) {
		for (int i = 1; i < stops.size(); i++) {
			stops.get(i - 1).setNextStop(stops.get(i), this, t);
		}
	}

	/**
	 * fonction retourne la liste des arrêts
	 * 
	 * @param void
	 * @return List<StopEntry>
	 * 
	 */
	public List<StopEntry> getPath() {
		return new ArrayList<>(this.stops);
	}

}
