package com.smartparking.parking.pricing;

import java.math.BigDecimal;
import java.time.Instant;

/** One fixed fee, no matter how long the car stays. */
public class FlatRatePricing implements PricingStrategy {
    private final BigDecimal flatFee;
    private final int freeMinutes;

    public FlatRatePricing(BigDecimal flatFee, int freeMinutes) {
        this.flatFee = flatFee;
        this.freeMinutes = freeMinutes;
    }

    @Override
    public BigDecimal calculateCost(Instant entryTime, Instant exitTime) {
        boolean free = PricingMath.isFree(entryTime, exitTime, freeMinutes);
        return PricingMath.money(free ? BigDecimal.ZERO : flatFee);
    }
}
