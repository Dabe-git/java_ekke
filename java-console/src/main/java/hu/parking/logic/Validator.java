package hu.parking.logic;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;

// Bemeneti adatok ellenőrzése (csak statikus metódusok)
public final class Validator {

    // ABC-123 (régi) vagy AA-BC-123 (új) formátum
    private static final String PLATE_PATTERN = "^([A-Z]{3}-\\d{3}|[A-Z]{2}-[A-Z]{2}-\\d{3})$";

    // STRICT: a 24:00-t és a 25:00-t is elutasítja
    private static final DateTimeFormatter TIME_FORMAT =
            DateTimeFormatter.ofPattern("HH:mm").withResolverStyle(ResolverStyle.STRICT);

    private Validator() {
        // nem példányosítható
    }

    // Visszaadja a rendszámot nagybetűsen, szóközök nélkül; hibás formátumnál kivételt dob
    public static String normalizePlate(String plate) {
        if (plate == null) {
            throw new ValidationException("Hibás rendszám. Formátum: ABC-123 vagy AA-BC-123.");
        }
        String normalized = plate.trim().toUpperCase();
        if (!normalized.matches(PLATE_PATTERN)) {
            throw new ValidationException("Hibás rendszám. Formátum: ABC-123 vagy AA-BC-123.");
        }
        return normalized;
    }

    // "ÓÓ:PP" szöveg -> a megadott nap ennyi órakor (a UI a mai napot adja át)
    public static LocalDateTime parseTime(String text, LocalDate date) {
        if (text == null) {
            throw new ValidationException("Hibás időformátum. Formátum: ÓÓ:PP.");
        }
        try {
            LocalTime time = LocalTime.parse(text.trim(), TIME_FORMAT);
            return LocalDateTime.of(date, time);
        } catch (DateTimeParseException e) {
            throw new ValidationException("Hibás időformátum. Formátum: ÓÓ:PP.");
        }
    }

    // "ÉÉÉÉ-HH" szöveg -> hónap (a havi összesítéshez)
    public static YearMonth parseMonth(String text) {
        if (text == null) {
            throw new ValidationException("Hibás hónapformátum. Formátum: ÉÉÉÉ-HH.");
        }
        try {
            return YearMonth.parse(text.trim());
        } catch (DateTimeParseException e) {
            throw new ValidationException("Hibás hónapformátum. Formátum: ÉÉÉÉ-HH.");
        }
    }
}
