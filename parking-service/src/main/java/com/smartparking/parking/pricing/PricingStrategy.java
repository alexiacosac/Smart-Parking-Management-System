package com.smartparking.parking.pricing;

import java.math.BigDecimal;
import java.time.Instant;

/** Strategy pattern: one interface for every pricing rule. */
public interface PricingStrategy {
    BigDecimal calculateCost(Instant entryTime, Instant exitTime);
}
