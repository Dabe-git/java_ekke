package hu.parking.container;

import hu.parking.logic.ValidationException;
import hu.parking.logic.Validator;
import hu.parking.model.ParkingSession;
import hu.parking.model.StreetParking;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Tárolóosztály: a parkolások listája, keresés, szűrés, összesítés
public class ParkingLog {

    private final List<ParkingSession> sessions = new ArrayList<>();
    private final Clock clock; // tesztekben rögzített idő adható meg
    private int nextId = 1;

    public ParkingLog(Clock clock) {
        this.clock = clock;
    }

    // Az aktuális idő percre kerekítve (a díjszámítás egész percekkel dolgozik)
    public LocalDateTime now() {
        return LocalDateTime.now(clock).truncatedTo(ChronoUnit.MINUTES);
    }

    public ParkingSession add(ParkingSession session) {
        if (session.getStart().isAfter(LocalDateTime.now(clock))) {
            throw new ValidationException("A kezdési idő nem lehet a jövőben.");
        }
        checkNoActiveSession(session.getPlate());
        session.setId(nextId);
        nextId++;
        sessions.add(session);
        return session;
    }

    public void remove(int id) {
        sessions.remove(findById(id));
    }

    public ParkingSession findById(int id) {
        for (ParkingSession session : sessions) {
            if (session.getId() == id) {
                return session;
            }
        }
        throw new ValidationException("Nincs ilyen azonosítójú parkolás.");
    }

    // Közös művelet: bármelyik gyerektípust ugyanígy zárja le
    public ParkingSession closeSession(int id, LocalDateTime end) {
        ParkingSession session = findById(id);
        if (end.isAfter(LocalDateTime.now(clock))) {
            throw new ValidationException("A befejezés nem lehet a jövőben.");
        }
        session.close(end);
        return session;
    }

    // --- Keresés és szűrés ---

    public List<ParkingSession> findByPlate(String plate) {
        String normalized = Validator.normalizePlate(plate);
        return sessions.stream()
                .filter(s -> s.getPlate().equals(normalized))
                .toList();
    }

    public List<ParkingSession> getActive() {
        return sessions.stream()
                .filter(ParkingSession::isActive)
                .toList();
    }

    public List<ParkingSession> getByType(Class<? extends ParkingSession> type) {
        return sessions.stream()
                .filter(type::isInstance)
                .toList();
    }

    // Csak utcai parkolásnak lehet időkorlát-túllépése
    public List<StreetParking> getOverLimit() {
        List<StreetParking> result = new ArrayList<>();
        for (ParkingSession session : sessions) {
            if (session instanceof StreetParking street && street.isOverLimit()) {
                result.add(street);
            }
        }
        return result;
    }

    // --- Összesítések (a hónapot a kezdés napja dönti el) ---

    // Az adott hónapban kezdett, már lezárt parkolások (összesítéshez, exporthoz)
    public List<ParkingSession> getClosedInMonth(YearMonth month) {
        return sessions.stream()
                .filter(s -> !s.isActive())
                .filter(s -> YearMonth.from(s.getStart()).equals(month))
                .toList();
    }

    // Polimorfizmus: a getCost() típustól függetlenül hívható
    public int monthlyTotal(YearMonth month) {
        return getClosedInMonth(month).stream()
                .mapToInt(ParkingSession::getCost)
                .sum();
    }

    public Map<String, Integer> totalsByType(YearMonth month) {
        Map<String, Integer> totals = new LinkedHashMap<>();
        for (ParkingSession session : getClosedInMonth(month)) {
            totals.merge(session.getTypeName(), session.getCost(), Integer::sum);
        }
        return totals;
    }

    public int countOverLimit(YearMonth month) {
        return (int) getOverLimit().stream()
                .filter(s -> YearMonth.from(s.getStart()).equals(month))
                .count();
    }

    // Csak olvasható másolat, kívülről nem módosítható
    public List<ParkingSession> getAll() {
        return List.copyOf(sessions);
    }

    // Egy rendszámhoz egyszerre csak egy aktív parkolás lehet (a UI már a rendszám után ellenőrzi)
    public void checkNoActiveSession(String plate) {
        String normalized = Validator.normalizePlate(plate);
        boolean hasActive = sessions.stream()
                .anyMatch(s -> s.isActive() && s.getPlate().equals(normalized));
        if (hasActive) {
            throw new ValidationException("A(z) " + normalized + " autónak már van aktív parkolása.");
        }
    }
}
