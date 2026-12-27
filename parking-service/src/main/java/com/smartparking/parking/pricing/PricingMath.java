package com.smartparking.parking.pricing;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;

final class PricingMath {
    private PricingMath() {
    }

    /** Every started hour counts as a full hour: 130 minutes = 3 hours. */
    static long startedHours(Duration duration) {
        long seconds = duration.toSeconds();
        return (seconds + 3599) / 3600;
    }

    static boolean isFree(Instant entry, Instant exit, int freeMinutes) {
        return Duration.between(entry, exit).compareTo(Duration.ofMinutes(freeMinutes)) <= 0;
    }

    static BigDecimal money(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP);
    }
}
