package com.sudee.backend.order;

import com.sudee.backend.district.District;
import java.math.BigDecimal;
import java.math.RoundingMode;
import org.springframework.stereotype.Service;

/**
 * 计价规则见 docs/spec/product-spec.md 第 6.1 节。金额单位为整数“分”。
 */
@Service
public class PricingService {

    private static final double EARTH_RADIUS_KM = 6371.0;
    private static final double DISTANCE_FACTOR = 1.3;
    private static final int BASE_DISTANCE_KM = 3;
    private static final int BASE_DISTANCE_FEE = 600;
    private static final int PER_KM_FEE = 200;
    private static final BigDecimal FREE_WEIGHT_KG = new BigDecimal("5");
    private static final int PER_KG_WEIGHT_FEE = 100;

    public QuoteData quote(District pickup, District delivery, BigDecimal weightKg) {
        int distanceKm = calculateDistanceKm(pickup, delivery);
        int distanceFee = distanceFee(distanceKm);
        int weightFee = weightFee(weightKg);
        return new QuoteData(distanceKm, distanceFee, weightFee, distanceFee + weightFee);
    }

    public int calculateDistanceKm(District pickup, District delivery) {
        double distanceKm = haversineKm(pickup, delivery) * DISTANCE_FACTOR;
        return (int) Math.max(1, Math.ceil(distanceKm));
    }

    public int distanceFee(int distanceKm) {
        return BASE_DISTANCE_FEE + Math.max(0, distanceKm - BASE_DISTANCE_KM) * PER_KM_FEE;
    }

    public int weightFee(BigDecimal weightKg) {
        BigDecimal excess = weightKg.subtract(FREE_WEIGHT_KG).max(BigDecimal.ZERO);
        int roundedUpKg = excess.setScale(0, RoundingMode.CEILING).intValueExact();
        return roundedUpKg * PER_KG_WEIGHT_FEE;
    }

    private double haversineKm(District pickup, District delivery) {
        double lat1 = Math.toRadians(pickup.getLatitude().doubleValue());
        double lon1 = Math.toRadians(pickup.getLongitude().doubleValue());
        double lat2 = Math.toRadians(delivery.getLatitude().doubleValue());
        double lon2 = Math.toRadians(delivery.getLongitude().doubleValue());
        double dLat = lat2 - lat1;
        double dLon = lon2 - lon1;
        double h = Math.pow(Math.sin(dLat / 2), 2)
                + Math.cos(lat1) * Math.cos(lat2) * Math.pow(Math.sin(dLon / 2), 2);
        return EARTH_RADIUS_KM * 2 * Math.asin(Math.min(1.0, Math.sqrt(h)));
    }
}
