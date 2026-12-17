package model;

import java.time.YearMonth;

/** Default checkout details; only fictional payment profiles are supported. */
public class BillingDetails {
    public Address shipping, billing;
    public Payment payment;

    public static class Address {
        public String street, city, province, postalCode, country;
        public boolean valid() {
            return text(street, 200) && text(city, 100) && text(province, 100)
                    && text(postalCode, 20) && text(country, 100);
        }
    }
    public static class Payment {
        public String cardholderName, testToken, lastFour;
        public Integer expiryMonth, expiryYear;
        public boolean valid() {
            if (!text(cardholderName, 100) || !knownToken(testToken)
                    || expiryMonth == null || expiryMonth < 1 || expiryMonth > 12
                    || expiryYear == null || expiryYear > YearMonth.now().getYear() + 20
                    || expiryYear < YearMonth.now().getYear()) return false;
            return !YearMonth.of(expiryYear, expiryMonth).isBefore(YearMonth.now());
        }
        public static boolean knownToken(String token) {
            return "TEST_APPROVE".equals(token) || "TEST_DECLINE".equals(token);
        }
        public String derivedLastFour() {
            return "TEST_APPROVE".equals(testToken) ? "4242" : "0002";
        }
    }
    public boolean valid() {
        return shipping != null && shipping.valid() && billing != null && billing.valid()
                && payment != null && payment.valid();
    }
    private static boolean text(String s, int max) {
        return s != null && !s.trim().isEmpty() && s.trim().length() <= max;
    }
}
