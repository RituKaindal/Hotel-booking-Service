package hotel.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public class RoomRequest {
    @NotBlank
    private String type;
    @Min(1)
    private int capacity;
    @Min(1)
    private int count;
    @NotNull
    @DecimalMin("0.01") @Digits(integer = 12, fraction = 2)
    private BigDecimal price;

    public RoomRequest() {
    }

    public RoomRequest(String type,
            int capacity,
            int count,
            BigDecimal price) {
        this.type = type;
        this.capacity = capacity;
        this.count = count;
        this.price = price;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public int getCapacity() {
        return capacity;
    }

    public void setCapacity(int capacity) {
        this.capacity = capacity;
    }

    public int getCount() {
        return count;
    }

    public void setCount(int count) {
        this.count = count;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }
}
