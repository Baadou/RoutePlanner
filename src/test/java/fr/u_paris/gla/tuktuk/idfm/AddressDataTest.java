package fr.u_paris.gla.tuktuk.idfm;


import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class AddressDataTest {

    private AddressData addressData;

    @BeforeEach
    void setUp() {
        addressData = new AddressData();
    }

    @Test
    void testAddAndRetrieveAddressSuccessfully() {
        String[] line = {
                "12",          // INDEX_NUMERO
                "Rue de Rivoli", // INDEX_RUE
                "Paris",         // INDEX_VILLE
                "48.8566",       // INDEX_LATITUDE
                "2.3522"         // INDEX_LONGITUDE
        };

        addressData.addAddress(line);

        Optional<AddressData.Coordinate> coord = addressData.getCoordination("paris", "rue de rivoli", "12");
        assertTrue(coord.isPresent());

        AddressData.Coordinate c = coord.get();
        assertEquals(48.8566, c.latitude, 0.00001);
        assertEquals(2.3522, c.longitude, 0.00001);
    }

    @Test
    void testGetCoordinationReturnsEmptyIfCityNotFound() {
        Optional<AddressData.Coordinate> coord = addressData.getCoordination("unknown", "rue", "1");
        assertTrue(coord.isEmpty());
    }

    @Test
    void testGetCoordinationReturnsEmptyIfStreetNotFound() {
        String[] line = {"10", "Rue des Fleurs", "Lyon", "45.75", "4.85"};
        addressData.addAddress(line);

        Optional<AddressData.Coordinate> coord = addressData.getCoordination("lyon", "rue inconnue", "10");
        assertTrue(coord.isEmpty());
    }

    @Test
    void testGetCoordinationReturnsEmptyIfNumberNotFound() {
        String[] line = {"15", "Avenue des Champs", "Marseille", "43.2965", "5.3698"};
        addressData.addAddress(line);

        Optional<AddressData.Coordinate> coord = addressData.getCoordination("marseille", "avenue des champs", "99");
        assertTrue(coord.isEmpty());
    }

    @Test
    void testMultipleAddressesInSameCityAndStreet() {
        String[] address1 = {"1", "Boulevard Haussmann", "Paris", "48.8738", "2.3316"};
        String[] address2 = {"2", "Boulevard Haussmann", "Paris", "48.8740", "2.3320"};
        addressData.addAddress(address1);
        addressData.addAddress(address2);

        Optional<AddressData.Coordinate> coord1 = addressData.getCoordination("paris", "boulevard haussmann", "1");
        Optional<AddressData.Coordinate> coord2 = addressData.getCoordination("paris", "boulevard haussmann", "2");

        assertTrue(coord1.isPresent());
        assertEquals(48.8738, coord1.get().latitude, 0.0001);

        assertTrue(coord2.isPresent());
        assertEquals(48.8740, coord2.get().latitude, 0.0001);
    }
}
