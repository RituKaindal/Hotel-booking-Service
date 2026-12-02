package hotel.policy;

import hotel.model.Booking;
import java.math.BigDecimal;
import java.time.LocalDate;

public interface RefundPolicy {
    BigDecimal refund(Booking booking, LocalDate today);
}
