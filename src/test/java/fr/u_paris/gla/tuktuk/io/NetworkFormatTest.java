package fr.u_paris.gla.tuktuk.io;

import static org.junit.jupiter.api.Assertions.*;

import java.text.NumberFormat;
import java.text.DecimalFormat;
import java.time.Duration;
import java.time.format.DateTimeParseException;

import org.junit.jupiter.api.Test;

class NetworkFormatTest {

    @Test
    void parseDuration_validSsMm_returnsNegativeDuration() {
        // "01:30" => LocalTime.parse("00:01:30") puis ZERO – time = -90s
        Duration d = NetworkFormat.parseDuration("01:30");
        assertEquals(Duration.ofSeconds(-90), d);
    }

    @Test
    void parseDuration_invalidFormat_throwsException() {
        assertThrows(DateTimeParseException.class, () -> NetworkFormat.parseDuration("bad-format"));
    }

    @Test
    void formatDuration_minutesAndSecondsFormatsCorrectly() {
        Duration d = Duration.ofMinutes(5).plusSeconds(7);
        // 5 minutes and 7 seconds => "5:07"
        String s = NetworkFormat.formatDuration(d);
        assertEquals("5:07", s);
    }

    @Test
    void getGPSFormatter_hasCorrectPrecision() {
        NumberFormat fmt = NetworkFormat.getGPSFormatter();
        assertEquals(18, fmt.getMaximumFractionDigits());
        // Vérifier qu'il utilise la locale ENGLISH
        assertEquals('.', ((DecimalFormat) fmt).getDecimalFormatSymbols().getDecimalSeparator());
    }

    @Test
    void estimateTravelSeconds_zeroDistanceReturnsOnlyStopTime() {
        // Métro: stopTime=0.2min, => 0.2*60=12s
        assertEquals(12L, NetworkFormat.estimateTravelSeconds(0.0, "metro"));
        // RER: stopTime=0.6min => 36s
        assertEquals(36L, NetworkFormat.estimateTravelSeconds(0.0, "rer"));
        // Tram: stopTime=0.5min => 30s
        assertEquals(30L, NetworkFormat.estimateTravelSeconds(0.0, "tram"));
        // Walk: stopTime=0 => 0s
        assertEquals(0L, NetworkFormat.estimateTravelSeconds(0.0, "walk"));
        // Bus (default): stopTime=0.5min => 30s
        assertEquals(30L, NetworkFormat.estimateTravelSeconds(0.0, "bus"));
        // Inconnu => même que bus
        assertEquals(30L, NetworkFormat.estimateTravelSeconds(0.0, "xyz"));
    }

    @Test
    void estimateTravelSeconds_nonZeroDistanceComputesCorrectly() {
        // Pour "metro" distance=3.5km => (3.5/35*60 + 0.2)*60 = (6 + 0.2)*60 = 372s
        long secs = NetworkFormat.estimateTravelSeconds(3.5, "metro");
        assertEquals(372L, secs);
    }

    @Test
    void getTransferPenaltySeconds_variousTypes() {
        assertEquals(180, NetworkFormat.getTransferPenaltySeconds("metro"));
        assertEquals(360, NetworkFormat.getTransferPenaltySeconds("RER"));
        assertEquals(480, NetworkFormat.getTransferPenaltySeconds("bus"));
        assertEquals(480, NetworkFormat.getTransferPenaltySeconds("noctilien"));
        assertEquals(300, NetworkFormat.getTransferPenaltySeconds("tram"));
        assertEquals(0, NetworkFormat.getTransferPenaltySeconds("marche"));
        assertEquals(0, NetworkFormat.getTransferPenaltySeconds("walk"));
        assertEquals(240, NetworkFormat.getTransferPenaltySeconds("unknown"));
        assertEquals(240, NetworkFormat.getTransferPenaltySeconds(null));
    }
}
