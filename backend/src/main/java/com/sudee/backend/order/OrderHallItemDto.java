package com.sudee.backend.order;

import com.sudee.backend.common.TimeFormat;
import com.sudee.backend.district.DistrictDto;
import java.math.BigDecimal;

/**
 * 订单大厅摘要：只包含公开字段，不包含地址、联系人、电话与备注。
 */
public record OrderHallItemDto(
        Long id,
        OrderStatus status,
        DistrictDto pickupDistrict,
        DistrictDto deliveryDistrict,
        int distanceKm,
        BigDecimal weightKg,
        ItemCategory itemCategory,
        String itemDescription,
        String expectedPickupTime,
        int totalAmount,
        String createdAt) {

    public static OrderHallItemDto from(OrderHallProjection order) {
        return new OrderHallItemDto(
                order.getId(),
                order.getStatus(),
                new DistrictDto(order.getPickupDistrictId(), order.getPickupDistrictName()),
                new DistrictDto(order.getDeliveryDistrictId(), order.getDeliveryDistrictName()),
                order.getDistanceKm(),
                order.getWeightKg(),
                order.getItemCategory(),
                order.getItemDescription(),
                TimeFormat.format(order.getExpectedPickupTime()),
                order.getTotalAmount(),
                TimeFormat.format(order.getCreatedAt()));
    }
}
