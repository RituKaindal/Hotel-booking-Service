package hotel;

import hotel.dto.BookingRequest;
import hotel.dto.PaymentRequest;
import hotel.dto.SearchCriteria;
import hotel.model.Booking;
import hotel.model.BookingStatus;
import hotel.model.DateRange;
import hotel.model.Property;
import hotel.model.RoomType;
import hotel.payment.PaymentGateway;
import hotel.repository.BookingRepository;
import hotel.repository.PropertyRepository;
import hotel.service.BookingService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@SpringBootTest
class BookingServiceTest {
    @Autowired
    BookingService service;
    @Autowired
    PropertyRepository properties;
    @Autowired
    BookingRepository bookings;
    @Autowired
    PaymentGateway gateway;
    LocalDate start = LocalDate.now().plusDays(5);

    @BeforeEach
    void setup() {
        clearInvocations(gateway);
        bookings.deleteAll();
        properties.deleteAll();
        // Use a single room to make inventory conflicts easy to verify.
        properties.save(new Property("p", "o", "Hotel", "Bangalore", "Whitefield", 4, Set.of("wifi"),
                List.of(new RoomType("DELUXE", 2, 1, new BigDecimal("1000")))));

    }

    private BookingRequest request(LocalDate day) {
        return new BookingRequest("p", "DELUXE", day, day.plusDays(2), 2);
    }

    private SearchCriteria search() {
        return new SearchCriteria("Bangalore", null, new DateRange(start, start.plusDays(2)), 2, null, null, 4,
                Set.of("wifi"));
    }

    @Test
    void shouldReservePayAndReleaseRoom() {
        assertEquals(1, service.searchProperties(search()).size());
        Booking booking = service.createBooking(request(start));
        assertEquals(0, new BigDecimal("2000").compareTo(booking.getAmount()));
        assertTrue(service.searchProperties(search()).isEmpty());
        assertThrows(IllegalStateException.class, () -> service.createBooking(request(start.plusDays(1))));
        Booking paid = service.makePayment(booking.getId(), new PaymentRequest("UPI", false));
        assertEquals(BookingStatus.CONFIRMED, paid.getStatus());
        assertEquals(paid.getPaymentId(), service.makePayment(booking.getId(), new PaymentRequest("UPI",
                false)).getPaymentId());
        // The repeated payment request must not reach the gateway twice.
        verify(gateway, times(1)).pay(any(BigDecimal.class), eq("UPI"), eq(false));
        Booking cancelled = service.cancelBooking(booking.getId());
        assertEquals(0, booking.getAmount().compareTo(cancelled.getRefund()));
        assertEquals(BookingStatus.CANCELLED, service.cancelBooking(booking.getId()).getStatus());
        // The same cancellation must not refund twice.
        verify(gateway, times(1)).refund(eq(paid.getPaymentId()), any(BigDecimal.class));
        assertEquals(1, service.searchProperties(search()).size());
        assertThrows(IllegalStateException.class, () -> service.makePayment(booking.getId(), new PaymentRequest("UPI", false)));
    }

    @Test
    void shouldReleaseRoomAfterFailedPayment() {
        Booking booking = service.createBooking(request(start));
        assertEquals(BookingStatus.PAYMENT_FAILED, service.makePayment(booking.getId(), new PaymentRequest("CARD", true)).getStatus());
        assertEquals(1, service.searchProperties(search()).size());
    }

    @Test
    void shouldAllowAdjacentDates() {
        service.createBooking(request(start));
        assertEquals(BookingStatus.PENDING_PAYMENT, service.createBooking(request(start.plusDays(2))).getStatus());
    }

    @Test
    void shouldRejectInvalidDatesAndGuests() {
        assertThrows(IllegalArgumentException.class, () -> new DateRange(start, start));
        assertThrows(IllegalArgumentException.class, () -> service.createBooking(new BookingRequest("p", "DELUXE",
                start, start.plusDays(1), 3)));
    }

    @Test
    void shouldPreventConcurrentDoubleBooking() throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(2);
        // Release both booking attempts together to test contention for the last room.
        CountDownLatch gate = new CountDownLatch(1);
        Callable<Boolean> task = () -> {
            gate.await();
            try {
                service.createBooking(request(start));
                return true;
            } catch (IllegalStateException e) {
                return false;
            }
        };
        try {
            Future<Boolean> a = pool.submit(task);
            Future<Boolean> booking = pool.submit(task);
            gate.countDown();
            // Exactly one request should succeed.
            assertNotEquals(a.get(5, TimeUnit.SECONDS), booking.get(5, TimeUnit.SECONDS));
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void shouldNotRefundUnpaidBooking() {
        Booking booking = service.createBooking(request(start));
        assertEquals(0, service.cancelBooking(booking.getId()).getRefund().signum());
    }

    @Test
    void shouldFilterRoomsByPrice() {
        assertTrue(service.searchProperties(new SearchCriteria(null, null, new DateRange(start, start.plusDays(1)), 1, null,
                new BigDecimal("500"), null, Set.of())).isEmpty());
    }
}
