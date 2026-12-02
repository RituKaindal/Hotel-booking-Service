package hotel.model;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.math.BigDecimal;

@Embeddable
public class RoomType {

    @Column(name = "room_type")
    private String type;
    // Maximum guests allowed in one room.
    private int capacity;
    // Total rooms of this type, not the remaining availability.
    @Column(name = "room_count")
    private int count;
    // Nightly price for one room.
    @Column(precision = 19, scale = 2)
    private BigDecimal price;

    protected RoomType() {
    }

    public RoomType(String type, int capacity, int count, BigDecimal price) {
        this.type = type;
        this.capacity = capacity;
        this.count = count;
        this.price = price;
    }

    public String getType() {
        return type;
    }

    public int getCapacity() {
        return capacity;
    }

    public int getCount() {
        return count;
    }

    public BigDecimal getPrice() {
        return price;
    }

}
