package hotel.model;

import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;

@Entity
@Table(name = "booking_data")
public class Booking {

    @Id
    private String id;
    private String propertyId;
    private String roomType;
    @Embedded
    private DateRange dates;
    private int guests;
    @Column(precision = 19, scale = 2)
    private BigDecimal amount;
    // Store the status name so enum ordering does not affect existing records.
    @Enumerated(EnumType.STRING)
    private BookingStatus status;
    private String paymentMethod;
    private String paymentId;
    @Column(precision = 19, scale = 2)
    private BigDecimal refund;

    protected Booking() {
    }

    public Booking(String id, String propertyId, String roomType, DateRange dates, int guests,
            BigDecimal amount, BookingStatus status, String paymentMethod, String paymentId,
            BigDecimal refund) {
        this.id = id;
        this.propertyId = propertyId;
        this.roomType = roomType;
        this.dates = dates;
        this.guests = guests;
        this.amount = amount;
        this.status = status;
        this.paymentMethod = paymentMethod;
        this.paymentId = paymentId;
        this.refund = refund;
    }

    public String getId() {
        return id;
    }

    public String getPropertyId() {
        return propertyId;
    }

    public String getRoomType() {
        return roomType;
    }

    public DateRange getDates() {
        return dates;
    }

    public int getGuests() {
        return guests;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public BookingStatus getStatus() {
        return status;
    }

    public String getPaymentMethod() {
        return paymentMethod;
    }

    public String getPaymentId() {
        return paymentId;
    }

    public BigDecimal getRefund() {
        return refund;
    }

    // Pending payments hold inventory just like confirmed bookings.
    public boolean isInventoryReserved() {
        return status == BookingStatus.PENDING_PAYMENT || status == BookingStatus.CONFIRMED;
    }

    // Only a pending booking can move to a payment outcome.
    public Booking paid(String method, String paymentId, boolean success) {
        if (status != BookingStatus.PENDING_PAYMENT) {
            throw new IllegalStateException("Booking cannot be paid");
        }
        return new Booking(id, propertyId, roomType, dates, guests, amount,
                success ? BookingStatus.CONFIRMED : BookingStatus.PAYMENT_FAILED, method, paymentId, BigDecimal.ZERO);
    }

    // Keep the original payment reference for refund tracking.
    public Booking cancelled(BigDecimal refund) {
        if (!isInventoryReserved()) {
            throw new IllegalStateException("Booking cannot be cancelled");
        }
        return new Booking(id, propertyId, roomType, dates, guests, amount, BookingStatus.CANCELLED,
                paymentMethod, paymentId, refund);
    }
}
