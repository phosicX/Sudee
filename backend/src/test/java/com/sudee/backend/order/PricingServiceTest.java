package com.sudee.backend.order;

import static org.assertj.core.api.Assertions.assertThat;

import com.sudee.backend.district.District;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class PricingServiceTest {

    private final PricingService pricingService = new PricingService();
    private final District center = district("中心区", "30.260000", "120.160000");
    private final District east = district("东城区", "30.260000", "120.210000");
    private final District airport = district("空港区", "30.330000", "120.100000");

    @Test
    void sameDistrictUsesMinimumOneKilometre() {
        QuoteData quote = pricingService.quote(center, center, new BigDecimal("1.2"));

        assertThat(quote.distanceKm()).isEqualTo(1);
        assertThat(quote.distanceFee()).isEqualTo(600);
        assertThat(quote.weightFee()).isZero();
        assertThat(quote.totalAmount()).isEqualTo(600);
    }

    @Test
    void distanceIsRoundedUpAfterSimulationFactor() {
        // 中心区 -> 东城区：haversine ≈ 4.802 km，×1.3 ≈ 6.243，向上取整为 7 km
        QuoteData quote = pricingService.quote(center, east, new BigDecimal("6.5"));

        assertThat(quote.distanceKm()).isEqualTo(7);
        assertThat(quote.distanceFee()).isEqualTo(1400);
        assertThat(quote.weightFee()).isEqualTo(200);
        assertThat(quote.totalAmount()).isEqualTo(1600);
    }

    @Test
    void farDistanceAndMaximumWeight() {
        QuoteData quote = pricingService.quote(center, airport, new BigDecimal("50.00"));

        assertThat(quote.distanceKm()).isEqualTo(13);
        assertThat(quote.distanceFee()).isEqualTo(2600);
        assertThat(quote.weightFee()).isEqualTo(4500);
        assertThat(quote.totalAmount()).isEqualTo(7100);
    }

    @Test
    void distanceFeeIncludesThreeKilometres() {
        assertThat(pricingService.distanceFee(1)).isEqualTo(600);
        assertThat(pricingService.distanceFee(3)).isEqualTo(600);
        assertThat(pricingService.distanceFee(4)).isEqualTo(800);
        assertThat(pricingService.distanceFee(13)).isEqualTo(2600);
    }

    @Test
    void weightFeeIsFreeUpToFiveKilogramsAndRoundsUpByKilogram() {
        assertThat(pricingService.weightFee(new BigDecimal("0.10"))).isZero();
        assertThat(pricingService.weightFee(new BigDecimal("5.00"))).isZero();
        assertThat(pricingService.weightFee(new BigDecimal("5.01"))).isEqualTo(100);
        assertThat(pricingService.weightFee(new BigDecimal("6.00"))).isEqualTo(100);
        assertThat(pricingService.weightFee(new BigDecimal("6.01"))).isEqualTo(200);
        assertThat(pricingService.weightFee(new BigDecimal("50.00"))).isEqualTo(4500);
    }

    private District district(String name, String latitude, String longitude) {
        return new District(name, new BigDecimal(latitude), new BigDecimal(longitude));
    }
}
