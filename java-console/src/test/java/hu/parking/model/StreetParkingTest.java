package hu.parking.model;

import hu.parking.logic.ValidationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StreetParkingTest {

    private static final LocalDateTime START = LocalDateTime.of(2026, 12, 10, 8, 0);
    private static final Zone ZONE = new Zone("Budapest – Belváros", 600, 180);

    private StreetParking parking;

    @BeforeEach
    void setUp() {
        parking = new StreetParking("abc-123", START, ZONE);
    }

    @ParameterizedTest
    @CsvSource({"1, 150", "15, 150", "16, 300", "80, 900", "210, 2100"})
    void costCountsStartedQuarterHours(int minutes, int expectedCost) {
        parking.close(START.plusMinutes(minutes));
        assertEquals(expectedCost, parking.getCost());
    }

    @Test
    void cheaperZoneUsesItsOwnRate() {
        StreetParking cheap = new StreetParking("ABC-123", START, new Zone("Eger – Centrum", 300, 120));
        cheap.close(START.plusMinutes(1));
        assertEquals(75, cheap.getCost());
    }

    @Test
    void overLimitAfterMaxMinutes() {
        parking.close(START.plusMinutes(181));
        assertTrue(parking.isOverLimit());
        assertEquals("[!] Túllépés", parking.getWarning());
    }

    @Test
    void exactlyMaxMinutesIsNotOverLimit() {
        parking.close(START.plusMinutes(180));
        assertFalse(parking.isOverLimit());
        assertEquals("", parking.getWarning());
    }

    @Test
    void activeSessionCostsNothing() {
        assertTrue(parking.isActive());
        assertEquals(0, parking.getCost());
    }

    @Test
    void closingTwiceThrows() {
        parking.close(START.plusMinutes(30));
        ValidationException e = assertThrows(ValidationException.class,
                () -> parking.close(START.plusMinutes(60)));
        assertEquals("Ez a parkolás már le van zárva.", e.getMessage());
    }

    @Test
    void endNotAfterStartThrows() {
        assertThrows(ValidationException.class, () -> parking.close(START));
        assertThrows(ValidationException.class, () -> parking.close(START.minusMinutes(1)));
        assertTrue(parking.isActive());
    }

    @Test
    void plateIsStoredNormalized() {
        assertEquals("ABC-123", parking.getPlate());
    }

    @Test
    void invalidPlateThrows() {
        assertThrows(ValidationException.class, () -> new StreetParking("ABC123", START, ZONE));
    }
}
