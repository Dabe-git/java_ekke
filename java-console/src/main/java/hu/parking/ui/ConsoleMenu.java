package hu.parking.ui;

import hu.parking.container.ParkingLog;
import hu.parking.export.CsvExporter;
import hu.parking.logic.ValidationException;
import hu.parking.logic.Validator;
import hu.parking.model.Garage;
import hu.parking.model.GarageParking;
import hu.parking.model.ParkingSession;
import hu.parking.model.StreetParking;
import hu.parking.model.Zone;

import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

// Konzolos menü: minden beolvasás és kiírás itt történik
public class ConsoleMenu {

    private static final String HEADER = String.format(
            "%3s | %-10s | %-9s | %-31s | %-16s | %-16s | %-11s | %9s | %s",
            "ID", "Típus", "Rendszám", "Helyszín", "Kezdés", "Befejezés", "Időtartam", "Díj", "Jelzés");

    private final ParkingLog log;
    private final List<Zone> zones;
    private final List<Garage> garages;
    private final Scanner scanner;

    public ConsoleMenu(ParkingLog log, List<Zone> zones, List<Garage> garages, Scanner scanner) {
        this.log = log;
        this.zones = zones;
        this.garages = garages;
        this.scanner = scanner;
    }

    // Főciklus: hibánál kiírja az üzenetet, és újra a menü jön
    public void run() {
        boolean running = true;
        while (running) {
            printMenu();
            if (!scanner.hasNextLine()) {
                break; // a bemenet véget ért
            }
            String choice = scanner.nextLine().trim();
            try {
                switch (choice) {
                    case "1" -> startStreetParking();
                    case "2" -> startGarageParking();
                    case "3" -> closeParking();
                    case "4" -> printTable(log.getAll());
                    case "5" -> printTable(log.getActive());
                    case "6" -> searchByPlate();
                    case "7" -> filterByType();
                    case "8" -> printTable(log.getOverLimit());
                    case "9" -> deleteParking();
                    case "10" -> printMonthlySummary();
                    case "11" -> exportMonthlyReport();
                    case "0" -> running = false;
                    default -> throw new ValidationException("Kérlek, a listában szereplő számot adj meg.");
                }
            } catch (ValidationException e) {
                System.out.println("Hiba: " + e.getMessage());
            }
        }
        System.out.println("Viszlát!");
    }

    private void printMenu() {
        System.out.println();
        System.out.println("=== Parkolási napló ===");
        System.out.println("1. Utcai parkolás indítása");
        System.out.println("2. Parkolóházas parkolás indítása");
        System.out.println("3. Parkolás lezárása");
        System.out.println("4. Összes parkolás listázása");
        System.out.println("5. Aktív parkolások");
        System.out.println("6. Keresés rendszám szerint");
        System.out.println("7. Szűrés típus szerint");
        System.out.println("8. Időkorlát-túllépések");
        System.out.println("9. Parkolás törlése");
        System.out.println("10. Havi összesítés");
        System.out.println("11. Havi jelentés exportálása (CSV)");
        System.out.println("0. Kilépés");
        System.out.print("Választás: ");
    }

    // --- Menüpontok ---

    private void startStreetParking() {
        String plate = readNewPlate();
        System.out.println("Zónák:");
        for (int i = 0; i < zones.size(); i++) {
            Zone zone = zones.get(i);
            System.out.printf("%d. %s (%d Ft/óra, max %d perc)%n",
                    i + 1, zone.name(), zone.hourlyRate(), zone.maxMinutes());
        }
        Zone zone = zones.get(readIndex("Zóna száma: ", zones.size()));
        LocalDateTime start = readTime("Kezdés (ÓÓ:PP, Enter = most): ");

        ParkingSession session = log.add(new StreetParking(plate, start, zone));
        System.out.println("Rögzítve: " + session.getId() + ". parkolás, " + session.getPlate()
                + ", " + session.getLocationName());
    }

    private void startGarageParking() {
        String plate = readNewPlate();
        System.out.println("Parkolóházak:");
        for (int i = 0; i < garages.size(); i++) {
            Garage garage = garages.get(i);
            System.out.printf("%d. %s (%d Ft/óra, max %d Ft/nap)%n",
                    i + 1, garage.name(), garage.hourlyRate(), garage.dailyMax());
        }
        Garage garage = garages.get(readIndex("Parkolóház száma: ", garages.size()));
        LocalDateTime start = readTime("Kezdés (ÓÓ:PP, Enter = most): ");

        ParkingSession session = log.add(new GarageParking(plate, start, garage));
        System.out.println("Rögzítve: " + session.getId() + ". parkolás, " + session.getPlate()
                + ", " + session.getLocationName());
    }

    private void closeParking() {
        List<ParkingSession> active = log.getActive();
        if (active.isEmpty()) {
            System.out.println("Nincs aktív parkolás.");
            return;
        }
        printTable(active);
        int id = readNumber("Lezárandó parkolás azonosítója: ");
        LocalDateTime end = readTime("Befejezés (ÓÓ:PP, Enter = most): ");

        ParkingSession session = log.closeSession(id, end);
        System.out.println("Lezárva: " + session.getTypeName() + ", " + session.getLocationName());
        System.out.println("Időtartam: " + session.getDurationText());
        System.out.println("Díj: " + session.getCost() + " Ft");
        if (session instanceof StreetParking street && street.isOverLimit()) {
            System.out.println("[!] Figyelem: túllépted a zóna időkorlátját ("
                    + street.getZone().maxMinutes() + " perc), bírság veszélye áll fenn!");
        }
    }

    private void searchByPlate() {
        String plate = readLine("Rendszám: ");
        printTable(log.findByPlate(plate));
    }

    private void filterByType() {
        System.out.println("1. Utcai");
        System.out.println("2. Parkolóház");
        int index = readIndex("Típus: ", 2);
        if (index == 0) {
            printTable(log.getByType(StreetParking.class));
        } else {
            printTable(log.getByType(GarageParking.class));
        }
    }

    private void deleteParking() {
        int id = readNumber("Törlendő parkolás azonosítója: ");
        log.remove(id);
        System.out.println("A(z) " + id + ". parkolás törölve.");
    }

    private void printMonthlySummary() {
        YearMonth month = readMonth();

        System.out.println("--- Havi összesítés: " + month + " ---");
        Map<String, Integer> byType = log.totalsByType(month);
        if (byType.isEmpty()) {
            System.out.println("Ebben a hónapban nincs lezárt parkolás.");
            return;
        }
        System.out.println("Összesen: " + log.monthlyTotal(month) + " Ft");
        for (Map.Entry<String, Integer> entry : byType.entrySet()) {
            System.out.println("  " + entry.getKey() + ": " + entry.getValue() + " Ft");
        }
        System.out.println("Időkorlát-túllépések száma: " + log.countOverLimit(month));
    }

    private void exportMonthlyReport() {
        YearMonth month = readMonth();
        if (log.getClosedInMonth(month).isEmpty()) {
            System.out.println("Ebben a hónapban nincs lezárt parkolás, nincs mit exportálni.");
            return;
        }
        Path file = Path.of("parkolas-" + month + ".csv");
        try {
            CsvExporter.save(file, CsvExporter.buildMonthlyReport(log, month));
            System.out.println("Mentve: " + file.toAbsolutePath());
        } catch (IOException e) {
            System.out.println("Hiba: a fájl mentése nem sikerült (" + e.getMessage() + ").");
        }
    }

    // --- Segédmetódusok a beolvasáshoz és a listázáshoz ---

    // Üres bemenet = aktuális hónap
    private YearMonth readMonth() {
        String text = readLine("Hónap (ÉÉÉÉ-HH, Enter = aktuális): ");
        if (text.isEmpty()) {
            return YearMonth.from(log.now());
        }
        return Validator.parseMonth(text);
    }

    private void printTable(List<? extends ParkingSession> sessions) {
        if (sessions.isEmpty()) {
            System.out.println("Nincs megjeleníthető parkolás.");
            return;
        }
        System.out.println(HEADER);
        System.out.println("-".repeat(HEADER.length()));
        for (ParkingSession session : sessions) {
            System.out.println(session);
        }
    }

    // Ha a bemenet véget ért, üres szöveget ad vissza
    private String readLine(String prompt) {
        System.out.print(prompt);
        if (!scanner.hasNextLine()) {
            return "";
        }
        return scanner.nextLine().trim();
    }

    // Új parkoláshoz: formátum és aktív parkolás ellenőrzése már a rendszám után
    private String readNewPlate() {
        String plate = Validator.normalizePlate(readLine("Rendszám: "));
        log.checkNoActiveSession(plate);
        return plate;
    }

    private int readNumber(String prompt) {
        try {
            return Integer.parseInt(readLine(prompt));
        } catch (NumberFormatException e) {
            throw new ValidationException("Kérlek, a listában szereplő számot adj meg.");
        }
    }

    // 1-től size-ig vár számot, 0-tól induló indexet ad vissza
    private int readIndex(String prompt, int size) {
        int number = readNumber(prompt);
        if (number < 1 || number > size) {
            throw new ValidationException("Kérlek, a listában szereplő számot adj meg.");
        }
        return number - 1;
    }

    // Üres bemenet = most (percre kerekítve)
    private LocalDateTime readTime(String prompt) {
        String text = readLine(prompt);
        if (text.isEmpty()) {
            return log.now();
        }
        return Validator.parseTime(text, log.now().toLocalDate());
    }
}
