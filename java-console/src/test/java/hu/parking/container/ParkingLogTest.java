package hu.parking.container;

import hu.parking.logic.ValidationException;
import hu.parking.model.Garage;
import hu.parking.model.GarageParking;
import hu.parking.model.ParkingSession;
import hu.parking.model.StreetParking;
import hu.parking.model.Zone;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ParkingLogTest {

    // "Most" mindig 2026-12-10 18:00:45
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-10T18:00:45Z"), ZoneOffset.UTC);
    private static final LocalDateTime TODAY_8 = LocalDateTime.of(2026, 12, 10, 8, 0);
    private static final YearMonth DECEMBER = YearMonth.of(2026, 12);

    private static final Zone BELVAROS = new Zone("Budapest – Belváros", 600, 180);
    private static final Garage DEBRECEN = new Garage("Debrecen – Belvárosi parkolóház", 300, 2500);

    private ParkingLog log;

    @BeforeEach
    void setUp() {
        log = new ParkingLog(CLOCK);
    }

    private StreetParking street(String plate, LocalDateTime start) {
        return new StreetParking(plate, start, BELVAROS);
    }

    private GarageParking garage(String plate, LocalDateTime start) {
        return new GarageParking(plate, start, DEBRECEN);
    }

    @Test
    void addAssignsIncreasingIds() {
        ParkingSession first = log.add(street("ABC-123", TODAY_8));
        ParkingSession second = log.add(garage("AA-BC-123", TODAY_8));
        assertEquals(1, first.getId());
        assertEquals(2, second.getId());
    }

    @Test
    void secondActiveSessionForSamePlateThrows() {
        log.add(street("ABC-123", TODAY_8));
        ValidationException e = assertThrows(ValidationException.class,
                () -> log.add(garage("abc-123", TODAY_8.plusHours(1))));
        assertEquals("A(z) ABC-123 autónak már van aktív parkolása.", e.getMessage());
    }

    @Test
    void checkNoActiveSessionCanBeCalledBeforeAdd() {
        log.checkNoActiveSession("ABC-123"); // még nincs: nem dob
        log.add(street("ABC-123", TODAY_8));
        assertThrows(ValidationException.class, () -> log.checkNoActiveSession("abc-123"));
    }

    @Test
    void newSessionAllowedAfterClosing() {
        log.add(street("ABC-123", TODAY_8));
        log.closeSession(1, TODAY_8.plusHours(1));
        ParkingSession again = log.add(street("ABC-123", TODAY_8.plusHours(2)));
        assertEquals(2, again.getId());
    }

    @Test
    void futureStartThrows() {
        ValidationException e = assertThrows(ValidationException.class,
                () -> log.add(street("ABC-123", TODAY_8.plusHours(11))));
        assertEquals("A kezdési idő nem lehet a jövőben.", e.getMessage());
        assertTrue(log.getAll().isEmpty());
    }

    @Test
    void startAtNowIsAllowed() {
        log.add(street("ABC-123", log.now()));
        assertEquals(1, log.getAll().size());
    }

    @Test
    void nowIsTruncatedToMinutes() {
        assertEquals(LocalDateTime.of(2026, 12, 10, 18, 0), log.now());
    }

    @Test
    void futureEndThrows() {
        log.add(street("ABC-123", TODAY_8));
        ValidationException e = assertThrows(ValidationException.class,
                () -> log.closeSession(1, LocalDateTime.of(2026, 12, 10, 18, 1)));
        assertEquals("A befejezés nem lehet a jövőben.", e.getMessage());
        assertTrue(log.findById(1).isActive());
    }

    @Test
    void endAtNowIsAllowed() {
        log.add(street("ABC-123", TODAY_8));
        log.closeSession(1, log.now());
        assertFalse(log.findById(1).isActive());
    }

    @Test
    void unknownIdThrows() {
        log.add(street("ABC-123", TODAY_8));
        assertThrows(ValidationException.class, () -> log.remove(99));
        assertThrows(ValidationException.class, () -> log.closeSession(99, TODAY_8.plusHours(1)));
        assertThrows(ValidationException.class, () -> log.findById(99));
    }

    @Test
    void removeDeletesSession() {
        log.add(street("ABC-123", TODAY_8));
        log.remove(1);
        assertTrue(log.getAll().isEmpty());
        assertThrows(ValidationException.class, () -> log.findById(1));
    }

    @Test
    void searchAndFilter() {
        log.add(street("ABC-123", TODAY_8));                // 1: túllépés lesz
        log.add(garage("AA-BC-123", TODAY_8));              // 2: aktív marad
        log.add(street("XYZ-999", TODAY_8));                // 3: időn belül
        log.closeSession(1, TODAY_8.plusMinutes(210));
        log.closeSession(3, TODAY_8.plusMinutes(60));

        assertEquals(List.of(1), ids(log.findByPlate("abc-123")));
        assertEquals(List.of(2), ids(log.getActive()));
        assertEquals(List.of(1, 3), ids(log.getByType(StreetParking.class)));
        assertEquals(List.of(2), ids(log.getByType(GarageParking.class)));
        assertEquals(List.of(1), ids(log.getOverLimit()));
    }

    @Test
    void monthlyTotalMixesTypesAndIgnoresActiveAndOtherMonths() {
        // Demó: 2100 Ft (utcai, 210 perc) + 2500 Ft (parkolóház, plafon)
        log.add(street("ABC-123", TODAY_8));
        log.add(garage("AA-BC-123", TODAY_8.minusHours(1)));
        log.closeSession(1, TODAY_8.plusMinutes(210));
        log.closeSession(2, TODAY_8.plusMinutes(570));

        log.add(street("XYZ-999", TODAY_8));                               // aktív: nem számít
        log.add(garage("BBB-111", LocalDateTime.of(2026, 11, 20, 9, 0)));  // novemberi
        log.closeSession(4, LocalDateTime.of(2026, 11, 20, 12, 0));

        assertEquals(4600, log.monthlyTotal(DECEMBER));
        assertEquals(Map.of("Utcai", 2100, "Parkolóház", 2500), log.totalsByType(DECEMBER));
        assertEquals(1, log.countOverLimit(DECEMBER));
        assertEquals(900, log.monthlyTotal(YearMonth.of(2026, 11)));
    }

    @Test
    void getAllCannotBeModified() {
        log.add(street("ABC-123", TODAY_8));
        List<ParkingSession> all = log.getAll();
        assertThrows(UnsupportedOperationException.class, () -> all.add(garage("AA-BC-123", TODAY_8)));
        assertThrows(UnsupportedOperationException.class, () -> all.remove(0));
    }

    private static List<Integer> ids(List<? extends ParkingSession> list) {
        return list.stream().map(ParkingSession::getId).toList();
    }
}
