package fr.u_paris.gla.tuktuk.mvc;

import fr.u_paris.gla.tuktuk.idfm.IDFAddressManager;
import fr.u_paris.gla.tuktuk.idfm.StopEntry;

public sealed interface Suggestion {
    public String name();

    public record Station(StopEntry entry, String nameLine, String transportType) implements Suggestion {
        @Override
        public String name() {
            return entry.lname;
        }
    }

    public record Address(IDFAddressManager.Address address) implements Suggestion {
        @Override
        public String name() {
            return address.name();
        }
    }
}
