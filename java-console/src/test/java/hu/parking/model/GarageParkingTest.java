package hu.parking.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GarageParkingTest {

    private static final LocalDateTime START = LocalDateTime.of(2026, 12, 10, 7, 0);
    private static final Garage GARAGE = new Garage("Budapest – Belvárosi parkolóház", 500, 4000);

    private GarageParking parking;

    @BeforeEach
    void setUp() {
        parking = new GarageParking("AA-BC-123", START, GARAGE);
    }

    @ParameterizedTest
    @CsvSource({
            "30, 500",     // megkezdett óra = teljes óra
            "61, 1000",    // 2 megkezdett óra
            "600, 4000",   // 10 óra: a napi maximum érvényes
            "1440, 4000",  // pontosan 1 nap
            "1560, 5000"   // 26 óra: 1 nap + 2 óra
    })
    void costCountsStartedHoursWithDailyCap(int minutes, int expectedCost) {
        parking.close(START.plusMinutes(minutes));
        assertEquals(expectedCost, parking.getCost());
    }

    @Test
    void activeSessionCostsNothing() {
        assertEquals(0, parking.getCost());
    }

    @Test
    void garageHasNoTimeLimitWarning() {
        parking.close(START.plusHours(26));
        assertEquals("", parking.getWarning());
    }

    @Test
    void typeAndLocationNames() {
        assertEquals("Parkolóház", parking.getTypeName());
        assertEquals("Budapest – Belvárosi parkolóház", parking.getLocationName());
    }
}
