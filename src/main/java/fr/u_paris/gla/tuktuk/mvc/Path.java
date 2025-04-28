package fr.u_paris.gla.tuktuk.mvc;

import java.util.List;

import fr.u_paris.gla.tuktuk.idfm.Itinerary.PathState;

public final record Path(List<PathState> stops) {
}
