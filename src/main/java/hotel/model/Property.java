package hotel.model;

import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Entity
@Table(name = "property_data")
public class Property {

    @Id
    private String id;
    private String ownerId;
    private String name;
    private String city;
    private String locality;
    private int stars;
    @ElementCollection(fetch = FetchType.EAGER)
    private Set<String> amenities;
    // Room types belong to a property and do not need their own entity IDs.
    @ElementCollection(fetch = FetchType.EAGER)
    @OrderColumn(name = "room_order")
    private List<RoomType> rooms;

    protected Property() {
    }

    public Property(String id, String ownerId, String name, String city, String locality, int stars,
            Set<String> amenities, List<RoomType> rooms) {
        this.id = id;
        this.ownerId = ownerId;
        this.name = name;
        this.city = city;
        this.locality = locality;
        this.stars = stars;
        this.amenities = new HashSet<>(amenities);
        this.rooms = new ArrayList<>(rooms);
    }

    public String getId() {
        return id;
    }

    public String getOwnerId() {
        return ownerId;
    }

    public String getName() {
        return name;
    }

    public String getCity() {
        return city;
    }

    public String getLocality() {
        return locality;
    }

    public int getStars() {
        return stars;
    }

    public Set<String> getAmenities() {
        return amenities;
    }

    public List<RoomType> getRooms() {
        return rooms;
    }

}
