package hotel.payment;

import java.math.BigDecimal;
import java.util.UUID;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@Configuration
public class PaymentConfig {

    @Bean
    public PaymentGateway paymentGateway() {
        // Use a mock at runtime so the booking flow can run without a payment provider.
        PaymentGateway gateway = mock(PaymentGateway.class);
        // Generate a separate transaction reference for each successful payment.
        when(gateway.pay(any(BigDecimal.class), anyString(), eq(false)))
                .thenAnswer(call -> UUID.randomUUID().toString());
        // Failed payments return null; void refunds succeed by default.
        return gateway;
    }
}
