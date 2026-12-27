package com.smartparking.parking.pricing;

import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import java.math.BigDecimal;
import java.time.LocalTime;
import java.time.ZoneId;

/**
 * The parameters an admin configures for a location. This is what is stored in the database and
 * sent over REST; toStrategy() turns it into the PricingStrategy that does the calculation.
 * Only the fields needed by the chosen type have to be filled in.
 */
@Embeddable
@JsonInclude(JsonInclude.Include.NON_NULL)
public record PricingRule(
        @Enumerated(EnumType.STRING) @Column(name = "pricing_type") PricingType type,
        BigDecimal hourlyRate,
        BigDecimal flatFee,
        BigDecimal peakRate,
        BigDecimal offPeakRate,
        LocalTime peakStart,
        LocalTime peakEnd,
        BigDecimal dailyCap,
        Integer freeMinutes) {

    public static PricingRule hourly(String rate, int freeMinutes) {
        return new PricingRule(PricingType.HOURLY, new BigDecimal(rate),
                null, null, null, null, null, null, freeMinutes);
    }

    public static PricingRule flatRate(String fee) {
        return new PricingRule(PricingType.FLAT_RATE, null, new BigDecimal(fee),
                null, null, null, null, null, 0);
    }

    public static PricingRule peakOffPeak(String peak, String offPeak, LocalTime start, LocalTime end) {
        return new PricingRule(PricingType.PEAK_OFF_PEAK, null, null, new BigDecimal(peak),
                new BigDecimal(offPeak), start, end, null, 0);
    }

    public static PricingRule dailyCap(String rate, String cap) {
        return new PricingRule(PricingType.DAILY_CAP, new BigDecimal(rate),
                null, null, null, null, null, new BigDecimal(cap), 0);
    }

    public PricingStrategy toStrategy(ZoneId zone) {
        if (type == null) {
            throw new IllegalArgumentException("pricing.type is required");
        }
        int free = freeMinutes == null ? 0 : freeMinutes;
        if (free < 0) {
            throw new IllegalArgumentException("pricing.freeMinutes cannot be negative");
        }
        return switch (type) {
            case HOURLY -> new HourlyPricing(amount(hourlyRate, "hourlyRate"), free);
            case FLAT_RATE -> new FlatRatePricing(amount(flatFee, "flatFee"), free);
            case PEAK_OFF_PEAK -> new PeakOffPeakPricing(amount(peakRate, "peakRate"),
                    amount(offPeakRate, "offPeakRate"), required(peakStart, "peakStart"),
                    required(peakEnd, "peakEnd"), free, zone);
            case DAILY_CAP -> new DailyCapPricing(amount(hourlyRate, "hourlyRate"),
                    amount(dailyCap, "dailyCap"), free);
        };
    }

    private BigDecimal amount(BigDecimal value, String field) {
        if (required(value, field).signum() < 0) {
            throw new IllegalArgumentException("pricing." + field + " cannot be negative");
        }
        return value;
    }

    private <T> T required(T value, String field) {
        if (value == null) {
            throw new IllegalArgumentException("pricing." + field + " is required for " + type);
        }
        return value;
    }
}
