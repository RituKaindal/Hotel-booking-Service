package hotel.repository;

import hotel.model.Booking;
import hotel.model.BookingStatus;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BookingRepository extends JpaRepository<Booking, String> {

    // Two stays overlap only if each starts before the other ends.
    // A checkout on the next guest's check-in date is allowed.
    @Query("select b from Booking b where b.propertyId = :propertyId "
            + "and b.roomType = :roomType and b.status in :statuses "
            + "and b.dates.checkIn < :checkOut and b.dates.checkOut > :checkIn")
    List<Booking> findOverlappingBookings(@Param("propertyId") String propertyId,
            @Param("roomType") String roomType,
            @Param("statuses") Collection<BookingStatus> statuses,
            @Param("checkOut") LocalDate checkOut, @Param("checkIn") LocalDate checkIn);
}
