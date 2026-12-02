package hotel.service;

import hotel.dto.BookingRequest;
import hotel.dto.PaymentRequest;
import hotel.dto.SearchCriteria;
import hotel.model.Booking;
import hotel.model.BookingStatus;
import hotel.model.DateRange;
import hotel.model.Property;
import hotel.model.RoomType;
import hotel.payment.PaymentGateway;
import hotel.policy.RefundPolicy;
import hotel.repository.BookingRepository;
import hotel.repository.PropertyRepository;
import hotel.util.IdGenerator;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.NoSuchElementException;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class BookingService {

    private final PropertyRepository propertyRepository;
    private final BookingRepository bookingRepository;
    private final PaymentGateway paymentGateway;
    private final Set<String> methods;
    private final RefundPolicy refundPolicy;

    public BookingService(PropertyRepository propertyRepository, BookingRepository bookingRepository,
                          PaymentGateway paymentGateway, RefundPolicy refundPolicy,
                          @Value("${payment.methods}") Set<String> methods) {
        this.propertyRepository = propertyRepository;
        this.bookingRepository = bookingRepository;
        this.paymentGateway = paymentGateway;
        this.methods = methods;
        this.refundPolicy = refundPolicy;
    }

    // A single lock keeps check-and-reserve and booking state changes atomic in this JVM.
    public synchronized List<Property> searchProperties(SearchCriteria search) {
        validateDates(search.getDates());
        List<Property> result = new ArrayList<>();
        for (Property property : propertyRepository.findAll()) {
            if (!PropertyFilter.matches(property, search)) {
                continue;
            }
            // Capacity, price and availability must all match the same room type.
            List<RoomType> rooms = new ArrayList<>();
            for (RoomType room : property.getRooms()) {
                if (room.getCapacity() < search.getGuests()) {
                    continue;
                }
                if (search.getMinPrice() != null && room.getPrice().compareTo(search.getMinPrice()) < 0) {
                    continue;
                }
                if (search.getMaxPrice() != null && room.getPrice().compareTo(search.getMaxPrice()) > 0) {
                    continue;
                }
                if (isRoomAvailable(property.getId(), room, search.getDates())) {
                    rooms.add(room);
                }
            }
            // Return only matching room types without changing the stored property.
            if (!rooms.isEmpty()) {
                result.add(new Property(property.getId(), property.getOwnerId(),
                        property.getName(), property.getCity(),
                        property.getLocality(), property.getStars(), property.getAmenities(), rooms));
            }
        }
        return result;
    }

    // Keep the availability check and save under the same lock.
    // This protects bookings within one running application instance.
    public synchronized Booking createBooking(BookingRequest request) {
        DateRange dates = new DateRange(request.getCheckIn(), request.getCheckOut());
        validateDates(dates);
        Property property = propertyRepository.findById(request.getPropertyId())
                .orElseThrow(() -> new NoSuchElementException("Property not found"));
        RoomType room = null;
        for (RoomType item : property.getRooms()) {
            if (item.getType().equalsIgnoreCase(request.getRoomType())) {
                room = item;
                break;
            }
        }
        if (room == null) {
            throw new NoSuchElementException("Room type not found");
        }
        if (request.getGuests() < 1 || request.getGuests() > room.getCapacity()) {
            throw new IllegalArgumentException("Invalid guest count");
        }
        if (!isRoomAvailable(property.getId(), room, dates)) {
            throw new IllegalStateException("Room not available");
        }
        // A pending booking reserves one room even before payment is made.
        String bookingId = IdGenerator.generate(bookingRepository::existsById);
        // The room price is per night, not per guest.
        long nights = dates.numberOfNights();
        BigDecimal totalAmount = room.getPrice().multiply(BigDecimal.valueOf(nights));
        Booking booking = new Booking(bookingId, property.getId(), room.getType(), dates,
                request.getGuests(), totalAmount, BookingStatus.PENDING_PAYMENT,
                null, null, BigDecimal.ZERO);
        return bookingRepository.save(booking);
    }

    private boolean isRoomAvailable(String propertyId, RoomType room, DateRange dates) {
        // Only pending and confirmed bookings occupy rooms.
        List<Booking> existingBookings = bookingRepository
                .findOverlappingBookings(
                        propertyId, room.getType(),
                        List.of(BookingStatus.PENDING_PAYMENT, BookingStatus.CONFIRMED),
                        dates.getCheckOut(), dates.getCheckIn());
        // Check each night separately: checkout does not consume inventory.
        for (LocalDate day = dates.getCheckIn();
                day.isBefore(dates.getCheckOut());
                day = day.plusDays(1)) {
            // Counting all overlapping bookings together could overcount rooms on different nights.
            int bookedRooms = 0;
            for (Booking booking : existingBookings) {
                if (booking.getDates().contains(day)) {
                    bookedRooms++;
                }
            }
            if (bookedRooms >= room.getCount()) {
                return false;
            }
        }
        return true;
    }

    // Limit the stay to one year to keep the nightly availability check bounded.
    private void validateDates(DateRange dates) {
        if (dates.getCheckIn().isBefore(LocalDate.now()) || dates.numberOfNights() > 365) {
            throw new IllegalArgumentException("Dates must be future or today, maximum 365 nights");
        }
    }

    public Booking getBooking(String id) {
        return bookingRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Booking not found"));
    }

    private String validatePaymentMethod(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Payment method required");
        }
        // Accept payment method names regardless of case.
        String value = name.toUpperCase(Locale.ROOT);
        if (!methods.contains(value)) {
            throw new IllegalArgumentException("Unsupported payment method");
        }
        return value;
    }

    public synchronized Booking makePayment(String id, PaymentRequest request) {
        Booking booking = getBooking(id);
        // A retry with the same payment method should not charge the guest again.
        if (booking.getStatus() == BookingStatus.CONFIRMED
                && booking.getPaymentMethod().equalsIgnoreCase(request.getMethod())) {
            return booking;
        }
        if (booking.getStatus() != BookingStatus.PENDING_PAYMENT) {
            throw new IllegalStateException("Booking cannot be paid");
        }
        if (booking.getDates().getCheckIn().isBefore(LocalDate.now())) {
            throw new IllegalStateException("Booking has expired");
        }
        String paymentMethod = validatePaymentMethod(request.getMethod());
        String paymentId = paymentGateway.pay(booking.getAmount(), paymentMethod, request.getFail());
        // A failed payment releases the reserved room through the status change.
        booking = booking.paid(paymentMethod, paymentId, paymentId != null);
        return bookingRepository.save(booking);
    }

    public synchronized Booking cancelBooking(String id) {
        Booking booking = getBooking(id);
        // Repeated cancellation requests must not trigger another refund.
        if (booking.getStatus() == BookingStatus.CANCELLED) {
            return booking;
        }
        if (!booking.isInventoryReserved() || !LocalDate.now().isBefore(booking.getDates().getCheckOut())) {
            throw new IllegalStateException("Booking cannot be cancelled");
        }
        // The refund policy decides the amount; unpaid bookings have nothing to refund.
        BigDecimal refund = refundPolicy.refund(booking, LocalDate.now());
        if (refund.signum() > 0) {
            paymentGateway.refund(booking.getPaymentId(), refund);
        }
        // Cancelled bookings are excluded from subsequent availability checks.
        booking = booking.cancelled(refund);
        return bookingRepository.save(booking);
    }
}
