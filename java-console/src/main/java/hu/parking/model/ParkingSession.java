package hu.parking.model;

import hu.parking.logic.ValidationException;
import hu.parking.logic.Validator;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

// Absztrakt ősosztály: minden parkolás közös adatai és viselkedése
public abstract class ParkingSession {

    private static final DateTimeFormatter DATE_TIME_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private int id;
    private final String plate;
    private final LocalDateTime start;
    private LocalDateTime end; // null = még aktív

    protected ParkingSession(String plate, LocalDateTime start) {
        this.plate = Validator.normalizePlate(plate);
        this.start = start;
    }

    // Az azonosítót a ParkingLog adja ki hozzáadáskor
    public void setId(int id) {
        this.id = id;
    }

    public int getId() {
        return id;
    }

    public String getPlate() {
        return plate;
    }

    public LocalDateTime getStart() {
        return start;
    }

    public LocalDateTime getEnd() {
        return end;
    }

    public boolean isActive() {
        return end == null;
    }

    // Aktív parkolásnál még nincs hossz
    public Duration getDuration() {
        if (isActive()) {
            return Duration.ZERO;
        }
        return Duration.between(start, end);
    }

    public void close(LocalDateTime end) {
        if (!isActive()) {
            throw new ValidationException("Ez a parkolás már le van zárva.");
        }
        if (!end.isAfter(start)) {
            throw new ValidationException("A befejezés nem lehet a kezdés előtt.");
        }
        this.end = end;
    }

    // Aktív parkolás díja 0, lezártnál a gyerekosztály számolja
    public int getCost() {
        if (isActive()) {
            return 0;
        }
        return calculateCost();
    }

    // Olvasható hossz a listához, pl. "3 ó 30 p"
    public String getDurationText() {
        if (isActive()) {
            return "folyamatban";
        }
        long minutes = getDuration().toMinutes();
        return String.format("%d ó %02d p", minutes / 60, minutes % 60);
    }

    // Figyelmeztetés a listában; alapból nincs, a gyerekosztály felülírhatja
    public String getWarning() {
        return "";
    }

    // Saját díjszámítás minden gyerekosztályban
    protected abstract int calculateCost();

    public abstract String getLocationName();

    public abstract String getTypeName();

    // Egy sor a listázáshoz
    @Override
    public String toString() {
        String endText = isActive() ? "folyamatban" : end.format(DATE_TIME_FORMAT);
        return String.format("%3d | %-10s | %-9s | %-31s | %s | %-16s | %-11s | %6d Ft | %s",
                id, getTypeName(), plate, getLocationName(),
                start.format(DATE_TIME_FORMAT), endText, getDurationText(),
                getCost(), getWarning());
    }
}
