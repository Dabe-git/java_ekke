package hu.parking.logic;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ValidatorTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 10);

    @ParameterizedTest
    @ValueSource(strings = {"ABC-123", "AA-BC-123"})
    void validPlatesAreAccepted(String plate) {
        assertEquals(plate, Validator.normalizePlate(plate));
    }

    @ParameterizedTest
    @ValueSource(strings = {"ABC123", "AB-123", "", "   "})
    void invalidPlatesThrow(String plate) {
        ValidationException e = assertThrows(ValidationException.class,
                () -> Validator.normalizePlate(plate));
        assertEquals("Hibás rendszám. Formátum: ABC-123 vagy AA-BC-123.", e.getMessage());
    }

    @Test
    void nullPlateThrows() {
        assertThrows(ValidationException.class, () -> Validator.normalizePlate(null));
    }

    @Test
    void plateIsNormalized() {
        assertEquals("ABC-123", Validator.normalizePlate("abc-123"));
        assertEquals("AA-BC-123", Validator.normalizePlate("  aa-bc-123 "));
    }

    @Test
    void validTimeIsParsedOnGivenDay() {
        assertEquals(LocalDateTime.of(2026, 12, 10, 8, 30), Validator.parseTime("08:30", TODAY));
    }

    @ParameterizedTest
    @ValueSource(strings = {"25:00", "24:00", "8.30", "abc", ""})
    void invalidTimeThrows(String text) {
        ValidationException e = assertThrows(ValidationException.class,
                () -> Validator.parseTime(text, TODAY));
        assertEquals("Hibás időformátum. Formátum: ÓÓ:PP.", e.getMessage());
    }

    @Test
    void validMonthIsParsed() {
        assertEquals(YearMonth.of(2026, 12), Validator.parseMonth("2026-12"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"2026-13", "12-2026", "2026-1", "abc", ""})
    void invalidMonthThrows(String text) {
        ValidationException e = assertThrows(ValidationException.class,
                () -> Validator.parseMonth(text));
        assertEquals("Hibás hónapformátum. Formátum: ÉÉÉÉ-HH.", e.getMessage());
    }
}
