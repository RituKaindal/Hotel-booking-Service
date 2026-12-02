package hotel;

import hotel.model.DateRange;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class DateRangeTest {
    @Test
    void shouldExcludeCheckoutDate() {
        LocalDate day = LocalDate.of(2030, 1, 1);
        DateRange dates = new DateRange(day, day.plusDays(2));
        assertEquals(2, dates.numberOfNights());
        assertTrue(dates.contains(day));
        // The room can be booked by another guest on checkout day.
        assertFalse(dates.contains(day.plusDays(2)));
        assertThrows(IllegalArgumentException.class, () -> new DateRange(day, day));
    }
}
