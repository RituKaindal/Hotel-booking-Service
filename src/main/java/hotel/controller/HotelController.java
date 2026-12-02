package hotel.controller;

import hotel.dto.BookingRequest;
import hotel.dto.OwnerRequest;
import hotel.dto.PaymentRequest;
import hotel.dto.PropertyRequest;
import hotel.dto.SearchCriteria;
import hotel.model.Booking;
import hotel.model.DateRange;
import hotel.model.Owner;
import hotel.model.Property;
import hotel.service.BookingService;
import hotel.service.PropertyService;
import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class HotelController {

    private final PropertyService propertyService;
    private final BookingService bookingService;

    public HotelController(PropertyService propertyService, BookingService bookingService) {
        this.propertyService = propertyService;
        this.bookingService = bookingService;
    }

    @PostMapping("/owners")
    @ResponseStatus(HttpStatus.CREATED)
    public Owner addOwner(@Valid @RequestBody OwnerRequest request) {
        return propertyService.addOwner(request);
    }

    @PostMapping("/properties")
    @ResponseStatus(HttpStatus.CREATED)
    public Property addProperty(@Valid @RequestBody PropertyRequest request) {
        return propertyService.addProperty(request);
    }

    @GetMapping("/properties")
    public List<Property> searchProperties(
            @RequestParam(name = "city", required = false) String city,
            @RequestParam(name = "locality", required = false) String locality,
            @RequestParam(name = "checkIn")
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkIn,
            @RequestParam(name = "checkOut")
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkOut,
            @RequestParam(name = "guests") int guests,
            @RequestParam(name = "minPrice", required = false) BigDecimal minPrice,
            @RequestParam(name = "maxPrice", required = false) BigDecimal maxPrice,
            @RequestParam(name = "minStars", required = false) Integer minStars,
            @RequestParam(name = "amenities", required = false) Set<String> amenities) {

        // Collect query parameters in one object before applying the search filters.
        SearchCriteria search = new SearchCriteria(city, locality, new DateRange(checkIn, checkOut),
                guests, minPrice, maxPrice, minStars, amenities);

        return bookingService.searchProperties(search);
    }

    @PostMapping("/bookings")
    @ResponseStatus(HttpStatus.CREATED)
    public Booking createBooking(@Valid @RequestBody BookingRequest request) {
        return bookingService.createBooking(request);
    }

    @GetMapping("/bookings/{id}")
    public Booking getBooking(@PathVariable("id") String id) {
        return bookingService.getBooking(id);
    }

    @PostMapping("/bookings/{id}/pay")
    public Booking makePayment(@PathVariable("id") String id, @Valid @RequestBody PaymentRequest request) {
        return bookingService.makePayment(id, request);
    }

    @PostMapping("/bookings/{id}/cancel")
    public Booking cancelBooking(@PathVariable("id") String id) {
        return bookingService.cancelBooking(id);
    }
}
