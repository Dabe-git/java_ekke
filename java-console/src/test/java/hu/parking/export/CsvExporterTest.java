package hu.parking.export;

import hu.parking.container.ParkingLog;
import hu.parking.model.Garage;
import hu.parking.model.GarageParking;
import hu.parking.model.StreetParking;
import hu.parking.model.Zone;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CsvExporterTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-10T18:00:00Z"), ZoneOffset.UTC);
    private static final LocalDateTime TODAY_6 = LocalDateTime.of(2026, 12, 10, 6, 0);
    private static final YearMonth DECEMBER = YearMonth.of(2026, 12);

    private ParkingLog log;

    // A demó adatai: 2100 Ft utcai (túllépéssel) + 2500 Ft parkolóház, plusz egy aktív
    @BeforeEach
    void setUp() {
        log = new ParkingLog(CLOCK);
        log.add(new StreetParking("ABC-123", TODAY_6, new Zone("Budapest – Belváros", 600, 180)));
        log.add(new GarageParking("AA-BC-123", TODAY_6.minusMinutes(330),
                new Garage("Debrecen – Belvárosi parkolóház", 300, 2500)));
        log.add(new StreetParking("XYZ-999", TODAY_6, new Zone("Eger – Centrum", 300, 120)));
        log.closeSession(1, TODAY_6.plusMinutes(210));
        log.closeSession(2, TODAY_6.plusMinutes(210));
    }

    @Test
    void reportContainsClosedSessionsAndSummary() {
        String expected = String.join("\r\n",
                "Azonosító;Típus;Rendszám;Helyszín;Kezdés;Befejezés;Időtartam (perc);Díj (Ft);Túllépés",
                "1;Utcai;ABC-123;Budapest – Belváros;2026-12-10 06:00;2026-12-10 09:30;210;2100;igen",
                "2;Parkolóház;AA-BC-123;Debrecen – Belvárosi parkolóház;2026-12-10 00:30;2026-12-10 09:30;540;2500;nem",
                "",
                "Összesen (Ft);4600",
                "Utcai (Ft);2100",
                "Parkolóház (Ft);2500",
                "Időkorlát-túllépések;1",
                "");
        assertEquals(expected, CsvExporter.buildMonthlyReport(log, DECEMBER));
    }

    @Test
    void emptyMonthHasHeaderAndZeroTotal() {
        String report = CsvExporter.buildMonthlyReport(log, YearMonth.of(2026, 11));
        assertTrue(report.startsWith("Azonosító;"));
        assertTrue(report.contains("Összesen (Ft);0"));
    }

    @Test
    void savedFileStartsWithBomAndIsUtf8(@TempDir Path dir) throws IOException {
        Path file = dir.resolve("jelentes.csv");
        CsvExporter.save(file, "Díj;Túllépés\r\n");

        byte[] bytes = Files.readAllBytes(file);
        assertArrayEquals(new byte[]{(byte) 0xEF, (byte) 0xBB, (byte) 0xBF},
                new byte[]{bytes[0], bytes[1], bytes[2]});
        assertEquals("﻿Díj;Túllépés\r\n", Files.readString(file, StandardCharsets.UTF_8));
    }
}
