package hotel.dto;

import hotel.model.DateRange;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.Set;

public class SearchCriteria {

    private String city;
    private String locality;
    private DateRange dates;
    private int guests;
    private BigDecimal minPrice;
    private BigDecimal maxPrice;
    private Integer minStars;
    private Set<String> amenities;

    public SearchCriteria(String city,
            String locality,
            DateRange dates,
            int guests,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            Integer minStars,
            Set<String> amenities) {
        if (guests < 1) {
            throw new IllegalArgumentException("Guest count must be positive");
        }
        if (minPrice != null && minPrice.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Minimum price cannot be negative");
        }
        if (maxPrice != null && maxPrice.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Maximum price cannot be negative");
        }
        if (minPrice != null && maxPrice != null && minPrice.compareTo(maxPrice) > 0) {
            throw new IllegalArgumentException("Invalid price range");
        }
        if (minStars != null && (minStars < 1 || minStars > 5)) {
            throw new IllegalArgumentException("Invalid star rating");
        }
        // No amenities supplied means no amenity filter.
        if (amenities == null) {
            amenities = Collections.emptySet();
        }
        this.city = city;
        this.locality = locality;
        this.dates = dates;
        this.guests = guests;
        this.minPrice = minPrice;
        this.maxPrice = maxPrice;
        this.minStars = minStars;
        this.amenities = amenities;
    }

    public String getCity() {
        return city;
    }

    public String getLocality() {
        return locality;
    }

    public DateRange getDates() {
        return dates;
    }

    public int getGuests() {
        return guests;
    }

    public BigDecimal getMinPrice() {
        return minPrice;
    }

    public BigDecimal getMaxPrice() {
        return maxPrice;
    }

    public Integer getMinStars() {
        return minStars;
    }

    public Set<String> getAmenities() {
        return amenities;
    }

}
