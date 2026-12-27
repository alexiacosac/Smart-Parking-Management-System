package com.smartparking.parking.pricing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import org.junit.jupiter.api.Test;

class PricingStrategyTest {
    private static final ZoneId ZONE = ZoneId.of("Europe/Bucharest");
    private static final ZonedDateTime EIGHT = ZonedDateTime.of(2026, 5, 4, 8, 0, 0, 0, ZONE);

    private static BigDecimal cost(PricingRule rule, ZonedDateTime entry, long minutes) {
        return rule.toStrategy(ZONE).calculateCost(entry.toInstant(), entry.plusMinutes(minutes).toInstant());
    }

    @Test
    void hourlyChargesEveryStartedHour() {
        PricingRule mall = PricingRule.hourly("5.00", 15);
        assertThat(cost(mall, EIGHT, 130)).isEqualByComparingTo("15.00"); // the example from requirement 4
        assertThat(cost(mall, EIGHT, 60)).isEqualByComparingTo("5.00");
        assertThat(cost(mall, EIGHT, 61)).isEqualByComparingTo("10.00");
    }

    @Test
    void firstFifteenMinutesAreFree() {
        PricingRule mall = PricingRule.hourly("5.00", 15);
        assertThat(cost(mall, EIGHT, 15)).isEqualByComparingTo("0");
        assertThat(cost(mall, EIGHT, 16)).isEqualByComparingTo("5.00");
    }

    @Test
    void flatRateIgnoresTheDuration() {
        assertThat(cost(PricingRule.flatRate("20"), EIGHT, 10)).isEqualByComparingTo("20");
        assertThat(cost(PricingRule.flatRate("20"), EIGHT, 3000)).isEqualByComparingTo("20");
    }

    @Test
    void peakAndOffPeakHoursAreChargedSeparately() {
        PricingRule rule = PricingRule.peakOffPeak("10", "4", LocalTime.of(8, 0), LocalTime.of(18, 0));
        assertThat(cost(rule, EIGHT.minusHours(1), 180)).isEqualByComparingTo("24"); // 07 off, 08 and 09 peak
        PricingRule night = PricingRule.peakOffPeak("10", "4", LocalTime.of(22, 0), LocalTime.of(6, 0));
        assertThat(cost(night, EIGHT.minusHours(3), 120)).isEqualByComparingTo("14"); // 05 peak, 06 off
    }

    @Test
    void dailyCapLimitsEachDay() {
        PricingRule rule = PricingRule.dailyCap("8", "60");
        assertThat(cost(rule, EIGHT, 120)).isEqualByComparingTo("16");
        assertThat(cost(rule, EIGHT, 10 * 60)).isEqualByComparingTo("60");
        assertThat(cost(rule, EIGHT, 25 * 60)).isEqualByComparingTo("68");
    }

    @Test
    void incompleteRuleIsRejected() {
        PricingRule rule = new PricingRule(PricingType.DAILY_CAP, BigDecimal.TEN, null, null, null, null, null, null, 0);
        assertThatIllegalArgumentException().isThrownBy(() -> rule.toStrategy(ZONE)).withMessageContaining("dailyCap");
    }
}
