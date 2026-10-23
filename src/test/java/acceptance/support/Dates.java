package acceptance.support;

import java.time.LocalDate;
import java.time.Month;
import java.util.Locale;

/** The dates of the scenarios are written "11 October 2026". */
public final class Dates {
    private Dates() {
    }

    public static LocalDate date(int day, String month, int year) {
        return LocalDate.of(year, Month.valueOf(month.toUpperCase(Locale.ROOT)), day);
    }
}
