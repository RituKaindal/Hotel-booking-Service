package hotel.policy;

import hotel.model.Booking;
import hotel.model.BookingStatus;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.springframework.stereotype.Component;

@Component
public class SimpleRefundPolicy implements RefundPolicy {

    public BigDecimal refund(Booking booking, LocalDate today) {
        // No refund is due if payment was never completed.
        if (booking.getStatus() != BookingStatus.CONFIRMED) {
            return BigDecimal.ZERO;
        }
        // Full refund before check-in; no refund from check-in onwards.
        return today.isBefore(booking.getDates().getCheckIn()) ? booking.getAmount() : BigDecimal.ZERO;
    }
}
