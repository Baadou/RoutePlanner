package fr.u_paris.gla.tuktuk.io;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class AddressFormatterTest {

    @Test
    void formatAddress_withNumberAndStreet_returnsNumberCommaStreet() {
        assertEquals(
                "12,rue de la Paix",
                AddressFormatter.formatAddress("12 rue de la Paix"));
    }

    @Test
    void formatAddress_withAlphanumericNumber_returnsNumberLetterCommaStreet() {
        assertEquals(
                "12B,avenue des Champs",
                AddressFormatter.formatAddress("12B avenue des Champs"));
    }

    @Test
    void formatAddress_withoutNumber_returnsStreetOnly() {
        assertEquals(
                "boulevard Saint-Germain",
                AddressFormatter.formatAddress("boulevard Saint-Germain"));
    }

    @Test
    void formatAddress_singleToken_returnsInputAsIs() {
        // Moins de 2 mots => retourne le string trim()
        assertEquals("123", AddressFormatter.formatAddress("123"));
        assertEquals("rue", AddressFormatter.formatAddress("  rue  "));
    }

    @Test
    void formatAddress_preservesCaseAndHandlesExtraSpaces() {
        assertEquals(
                "15,Rue du Test",
                AddressFormatter.formatAddress("  15   Rue   du   Test   "));
    }

    @Test
    void formatAddress_emptyOrBlank_returnsEmpty() {
        assertEquals("", AddressFormatter.formatAddress(""));
        assertEquals("", AddressFormatter.formatAddress("   "));
    }

    @Test
    void formatAddress_nonNumericFirstToken_treatedAsStreet() {
        // "12Apt" n'est pas purement numérique donc considéré comme rue
        assertEquals(
                "12Apt Rue de l'Église",
                AddressFormatter.formatAddress("12Apt Rue de l'Église"));
    }
}
