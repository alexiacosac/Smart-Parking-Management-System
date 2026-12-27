package com.smartparking.parking.pricing;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;

/** Hourly pricing, but never more than dailyCap for each 24 hours. */
public class DailyCapPricing implements PricingStrategy {
    private final BigDecimal hourlyRate;
    private final BigDecimal dailyCap;
    private final int freeMinutes;

    public DailyCapPricing(BigDecimal hourlyRate, BigDecimal dailyCap, int freeMinutes) {
        this.hourlyRate = hourlyRate;
        this.dailyCap = dailyCap;
        this.freeMinutes = freeMinutes;
    }

    @Override
    public BigDecimal calculateCost(Instant entryTime, Instant exitTime) {
        if (PricingMath.isFree(entryTime, exitTime, freeMinutes)) {
            return PricingMath.money(BigDecimal.ZERO);
        }
        long hours = PricingMath.startedHours(Duration.between(entryTime, exitTime));
        BigDecimal fullDay = hourlyRate.multiply(BigDecimal.valueOf(24)).min(dailyCap);
        BigDecimal lastDay = hourlyRate.multiply(BigDecimal.valueOf(hours % 24)).min(dailyCap);
        return PricingMath.money(fullDay.multiply(BigDecimal.valueOf(hours / 24)).add(lastDay));
    }
}
