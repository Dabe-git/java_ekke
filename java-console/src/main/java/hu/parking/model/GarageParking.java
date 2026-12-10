package hu.parking.model;

import java.time.LocalDateTime;

// Parkolóház: megkezdett órák, napi maximummal; nincs időkorlát
public class GarageParking extends ParkingSession {

    private final Garage garage;

    public GarageParking(String plate, LocalDateTime start, Garage garage) {
        super(plate, start);
        this.garage = garage;
    }

    public Garage getGarage() {
        return garage;
    }

    // Teljes napok: napi maximum; a maradék órák: óradíj, de legfeljebb napi maximum
    @Override
    protected int calculateCost() {
        long minutes = getDuration().toMinutes();
        long hours = (long) Math.ceil(minutes / 60.0);
        long fullDays = hours / 24;
        long remainingHours = hours % 24;
        long remainingCost = Math.min(remainingHours * garage.hourlyRate(), garage.dailyMax());
        return (int) (fullDays * garage.dailyMax() + remainingCost);
    }

    @Override
    public String getLocationName() {
        return garage.name();
    }

    @Override
    public String getTypeName() {
        return "Parkolóház";
    }
}
