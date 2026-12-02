package hotel.payment;

import java.math.BigDecimal;

public interface PaymentGateway {
    String pay(BigDecimal amount, String method, boolean fail);
    void refund(String paymentId, BigDecimal amount);
}
