package hotel.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.Set;

public class PropertyRequest {
    @NotBlank
    private String ownerId;
    @NotBlank
    private String name;
    @NotBlank
    private String city;
    @NotBlank
    private String locality;
    @Min(1)
    @Max(5)
    private int stars;
    @NotNull
    private Set<@NotBlank String> amenities;
    @NotEmpty
    private List<@NotNull @Valid RoomRequest> rooms;

    public PropertyRequest() {
    }

    public PropertyRequest(String ownerId,
            String name,
            String city,
            String locality,
            int stars,
            Set<String> amenities,
            List<RoomRequest> rooms) {
        this.ownerId = ownerId;
        this.name = name;
        this.city = city;
        this.locality = locality;
        this.stars = stars;
        this.amenities = amenities;
        this.rooms = rooms;
    }

    public String getOwnerId() {
        return ownerId;
    }

    public void setOwnerId(String ownerId) {
        this.ownerId = ownerId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public String getLocality() {
        return locality;
    }

    public void setLocality(String locality) {
        this.locality = locality;
    }

    public int getStars() {
        return stars;
    }

    public void setStars(int stars) {
        this.stars = stars;
    }

    public Set<String> getAmenities() {
        return amenities;
    }

    public void setAmenities(Set<String> amenities) {
        this.amenities = amenities;
    }

    public List<RoomRequest> getRooms() {
        return rooms;
    }

    public void setRooms(List<RoomRequest> rooms) {
        this.rooms = rooms;
    }
}
