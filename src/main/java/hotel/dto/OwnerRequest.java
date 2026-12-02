package hotel.dto;

import jakarta.validation.constraints.NotBlank;

public class OwnerRequest {
    @NotBlank
    private String name;

    public OwnerRequest() {
    }

    public OwnerRequest(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }
}
