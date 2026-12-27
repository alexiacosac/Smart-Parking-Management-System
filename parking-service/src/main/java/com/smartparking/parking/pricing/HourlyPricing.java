package com.smartparking.parking.pricing;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;

/** Rate x started hours. A stay not longer than freeMinutes costs nothing. */
public class HourlyPricing implements PricingStrategy {
    private final BigDecimal hourlyRate;
    private final int freeMinutes;

    public HourlyPricing(BigDecimal hourlyRate, int freeMinutes) {
        this.hourlyRate = hourlyRate;
        this.freeMinutes = freeMinutes;
    }

    @Override
    public BigDecimal calculateCost(Instant entryTime, Instant exitTime) {
        if (PricingMath.isFree(entryTime, exitTime, freeMinutes)) {
            return PricingMath.money(BigDecimal.ZERO);
        }
        long hours = PricingMath.startedHours(Duration.between(entryTime, exitTime));
        return PricingMath.money(hourlyRate.multiply(BigDecimal.valueOf(hours)));
    }
}
