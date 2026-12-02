package hotel.service;

import hotel.dto.SearchCriteria;
import hotel.model.Property;

public class PropertyFilter {

    // Check property-level filters here; room availability is handled by BookingService.
    public static boolean matches(Property property, SearchCriteria search) {
        if (search.getCity() != null
                && !search.getCity().equalsIgnoreCase(property.getCity())) {
            return false;
        }
        if (search.getLocality() != null
                && !search.getLocality().equalsIgnoreCase(property.getLocality())) {
            return false;
        }
        if (search.getMinStars() != null && property.getStars() < search.getMinStars()) {
            return false;
        }
        // The property must have every requested amenity.
        for (String amenity : search.getAmenities()) {
            boolean found = false;
            for (String value : property.getAmenities()) {
                if (value.equalsIgnoreCase(amenity)) {
                    found = true;
                    break;
                }
            }
            if (!found) {
                return false;
            }
        }
        return true;
    }
}
