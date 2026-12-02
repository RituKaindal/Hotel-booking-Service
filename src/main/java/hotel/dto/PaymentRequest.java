package hotel.dto;

import jakarta.validation.constraints.NotBlank;

public class PaymentRequest {
    @NotBlank
    private String method;
    private boolean fail;

    public PaymentRequest() {
    }

    public PaymentRequest(String method,
            boolean fail) {
        this.method = method;
        this.fail = fail;
    }

    public String getMethod() {
        return method;
    }

    public void setMethod(String method) {
        this.method = method;
    }

    public boolean getFail() {
        return fail;
    }

    public void setFail(boolean fail) {
        this.fail = fail;
    }
}
