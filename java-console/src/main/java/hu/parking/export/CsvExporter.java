package hu.parking.export;

import hu.parking.container.ParkingLog;
import hu.parking.model.ParkingSession;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.Map;

// Havi jelentés CSV-be: ';' elválasztó, UTF-8 BOM-mal (így a magyar Excel jól nyitja meg)
public final class CsvExporter {

    private static final String SEPARATOR = ";";
    private static final String NEW_LINE = "\r\n";
    private static final String BOM = "﻿";
    private static final DateTimeFormatter DATE_TIME_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private CsvExporter() {
        // nem példányosítható
    }

    // A jelentés szövege: fejléc, egy sor parkolásonként, végül az összesítés
    // (a helyszínnevekben nincs ';', ezért nem kell idézőjelezni)
    public static String buildMonthlyReport(ParkingLog log, YearMonth month) {
        StringBuilder csv = new StringBuilder();
        csv.append(String.join(SEPARATOR, "Azonosító", "Típus", "Rendszám", "Helyszín",
                "Kezdés", "Befejezés", "Időtartam (perc)", "Díj (Ft)", "Túllépés")).append(NEW_LINE);

        for (ParkingSession session : log.getClosedInMonth(month)) {
            csv.append(String.join(SEPARATOR,
                    String.valueOf(session.getId()),
                    session.getTypeName(),
                    session.getPlate(),
                    session.getLocationName(),
                    session.getStart().format(DATE_TIME_FORMAT),
                    session.getEnd().format(DATE_TIME_FORMAT),
                    String.valueOf(session.getDuration().toMinutes()),
                    String.valueOf(session.getCost()),
                    session.getWarning().isEmpty() ? "nem" : "igen")).append(NEW_LINE);
        }

        csv.append(NEW_LINE);
        csv.append("Összesen (Ft)").append(SEPARATOR).append(log.monthlyTotal(month)).append(NEW_LINE);
        for (Map.Entry<String, Integer> entry : log.totalsByType(month).entrySet()) {
            csv.append(entry.getKey()).append(" (Ft)").append(SEPARATOR).append(entry.getValue()).append(NEW_LINE);
        }
        csv.append("Időkorlát-túllépések").append(SEPARATOR).append(log.countOverLimit(month)).append(NEW_LINE);
        return csv.toString();
    }

    // Fájlba írás BOM-mal; a hibát a hívó (UI) kezeli
    public static void save(Path path, String content) throws IOException {
        Files.writeString(path, BOM + content, StandardCharsets.UTF_8);
    }
}
