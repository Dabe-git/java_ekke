package hu.parking;

import hu.parking.container.ParkingLog;
import hu.parking.model.Garage;
import hu.parking.model.Zone;
import hu.parking.ui.ConsoleMenu;

import java.time.Clock;
import java.util.List;
import java.util.Scanner;

// Belépési pont: díjszabások, napló és menü létrehozása
public class Main {

    public static void main(String[] args) {
        // Példa díjszabások (nem valós árak)
        List<Zone> zones = List.of(
                new Zone("Budapest – Belváros", 600, 180),
                new Zone("Budapest – Külső kerület", 300, 240),
                new Zone("Eger – Centrum", 300, 120));
        List<Garage> garages = List.of(
                new Garage("Budapest – Belvárosi parkolóház", 500, 4000),
                new Garage("Debrecen – Belvárosi parkolóház", 300, 2500));

        ParkingLog log = new ParkingLog(Clock.systemDefaultZone());
        ConsoleMenu menu = new ConsoleMenu(log, zones, garages, new Scanner(System.in));
        menu.run();
    }
}
