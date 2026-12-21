package com.sudee.backend.order;

import com.sudee.backend.common.TimeFormat;
import com.sudee.backend.district.DistrictDto;
import com.sudee.backend.user.User;
import java.math.BigDecimal;

public record OrderDto(
        Long id,
        OrderStatus status,
        PaymentStatus paymentStatus,
        Long senderId,
        String senderNickname,
        String senderPhone,
        Long riderId,
        String riderNickname,
        String riderPhone,
        DistrictDto pickupDistrict,
        String pickupAddress,
        String pickupContact,
        String pickupPhone,
        DistrictDto deliveryDistrict,
        String deliveryAddress,
        String receiverName,
        String receiverPhone,
        ItemCategory itemCategory,
        String itemDescription,
        BigDecimal weightKg,
        String expectedPickupTime,
        String note,
        int distanceKm,
        int distanceFee,
        int weightFee,
        int totalAmount,
        String paidAt,
        String refundedAt,
        String acceptedAt,
        String pickedUpAt,
        String deliveredAt,
        String completedAt,
        String cancelledAt,
        Long cancelledBy,
        String cancelReason,
        String createdAt,
        String updatedAt) {

    public static OrderDto from(Order order) {
        User sender = order.getSender();
        User rider = order.getRider();
        User cancelledBy = order.getCancelledBy();
        return new OrderDto(
                order.getId(),
                order.getStatus(),
                order.getPaymentStatus(),
                sender.getId(),
                sender.getNickname(),
                sender.getPhone(),
                rider == null ? null : rider.getId(),
                rider == null ? null : rider.getNickname(),
                rider == null ? null : rider.getPhone(),
                DistrictDto.from(order.getPickupDistrict()),
                order.getPickupAddress(),
                order.getPickupContact(),
                order.getPickupPhone(),
                DistrictDto.from(order.getDeliveryDistrict()),
                order.getDeliveryAddress(),
                order.getReceiverName(),
                order.getReceiverPhone(),
                order.getItemCategory(),
                order.getItemDescription(),
                order.getWeightKg(),
                TimeFormat.format(order.getExpectedPickupTime()),
                order.getNote(),
                order.getDistanceKm(),
                order.getDistanceFee(),
                order.getWeightFee(),
                order.getTotalAmount(),
                TimeFormat.format(order.getPaidAt()),
                TimeFormat.format(order.getRefundedAt()),
                TimeFormat.format(order.getAcceptedAt()),
                TimeFormat.format(order.getPickedUpAt()),
                TimeFormat.format(order.getDeliveredAt()),
                TimeFormat.format(order.getCompletedAt()),
                TimeFormat.format(order.getCancelledAt()),
                cancelledBy == null ? null : cancelledBy.getId(),
                order.getCancelReason(),
                TimeFormat.format(order.getCreatedAt()),
                TimeFormat.format(order.getUpdatedAt()));
    }
}
