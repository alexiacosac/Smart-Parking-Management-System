package com.smartparking.parking.pricing;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;

/** Each started hour is charged at the peak or off-peak rate, depending on the local time it begins. */
public class PeakOffPeakPricing implements PricingStrategy {
    private final BigDecimal peakRate;
    private final BigDecimal offPeakRate;
    private final LocalTime peakStart;
    private final LocalTime peakEnd;
    private final int freeMinutes;
    private final ZoneId zone;

    public PeakOffPeakPricing(BigDecimal peakRate, BigDecimal offPeakRate, LocalTime peakStart,
                              LocalTime peakEnd, int freeMinutes, ZoneId zone) {
        this.peakRate = peakRate;
        this.offPeakRate = offPeakRate;
        this.peakStart = peakStart;
        this.peakEnd = peakEnd;
        this.freeMinutes = freeMinutes;
        this.zone = zone;
    }

    @Override
    public BigDecimal calculateCost(Instant entryTime, Instant exitTime) {
        BigDecimal total = BigDecimal.ZERO;
        if (!PricingMath.isFree(entryTime, exitTime, freeMinutes)) {
            long hours = PricingMath.startedHours(Duration.between(entryTime, exitTime));
            for (long i = 0; i < hours; i++) {
                LocalTime start = entryTime.plus(Duration.ofHours(i)).atZone(zone).toLocalTime();
                total = total.add(isPeak(start) ? peakRate : offPeakRate);
            }
        }
        return PricingMath.money(total);
    }

    private boolean isPeak(LocalTime time) {
        if (peakStart.isBefore(peakEnd)) {
            return !time.isBefore(peakStart) && time.isBefore(peakEnd);
        }
        return !time.isBefore(peakStart) || time.isBefore(peakEnd); // the window crosses midnight
    }
}
