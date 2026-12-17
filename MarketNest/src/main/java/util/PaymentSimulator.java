package util;
import model.BillingDetails.Payment;
import java.util.UUID;

/** Fictional payment authorization only; no external charge. */
public final class PaymentSimulator {
    private PaymentSimulator() {}
    public static String authorize(Payment payment) {
        if (payment == null || !payment.valid() || !"TEST_APPROVE".equals(payment.testToken)) return null;
        return "DEMO-" + UUID.randomUUID();
    }
}
