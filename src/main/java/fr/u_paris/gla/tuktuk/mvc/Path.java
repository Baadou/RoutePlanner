package fr.u_paris.gla.tuktuk.mvc;

import java.util.List;

import fr.u_paris.gla.tuktuk.idfm.StopEntry;

public final record Path(List<StopEntry> stops) {}
