package hotel.model;

import jakarta.persistence.Embeddable;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

@Embeddable
public class DateRange {

    private LocalDate checkIn;
    private LocalDate checkOut;

    protected DateRange() {
    }

    public DateRange(LocalDate checkIn, LocalDate checkOut) {
        if (checkIn == null || checkOut == null || !checkOut.isAfter(checkIn)) {
            throw new IllegalArgumentException("Invalid date range");
        }
        this.checkIn = checkIn;
        this.checkOut = checkOut;
    }

    public LocalDate getCheckIn() {
        return checkIn;
    }

    public LocalDate getCheckOut() {
        return checkOut;
    }

    public long numberOfNights() {
        return ChronoUnit.DAYS.between(checkIn, checkOut);
    }

    // Check-in is inclusive and checkout is exclusive.
    public boolean contains(LocalDate day) {
        return !day.isBefore(checkIn) && day.isBefore(checkOut);
    }
}
