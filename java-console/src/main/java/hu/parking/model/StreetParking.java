package hu.parking.model;

import java.time.LocalDateTime;

// Utcai parkolás zónában: 15 perces egységek, maximális parkolási idővel
public class StreetParking extends ParkingSession {

    private static final int BLOCK_MINUTES = 15;

    private final Zone zone;

    public StreetParking(String plate, LocalDateTime start, Zone zone) {
        super(plate, start);
        this.zone = zone;
    }

    public Zone getZone() {
        return zone;
    }

    // Minden megkezdett 15 perc egy teljes egység
    @Override
    protected int calculateCost() {
        long minutes = getDuration().toMinutes();
        long blocks = (long) Math.ceil(minutes / (double) BLOCK_MINUTES);
        return (int) Math.round(blocks * BLOCK_MINUTES * zone.hourlyRate() / 60.0);
    }

    // Csak az utcai parkolásnak van időkorlátja (bírságveszély)
    public boolean isOverLimit() {
        return getDuration().toMinutes() > zone.maxMinutes();
    }

    @Override
    public String getWarning() {
        return isOverLimit() ? "[!] Túllépés" : "";
    }

    @Override
    public String getLocationName() {
        return zone.name();
    }

    @Override
    public String getTypeName() {
        return "Utcai";
    }
}
