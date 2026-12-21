package com.sudee.backend.order;

public enum OrderStatus {
    PENDING_PAYMENT,
    WAITING_RIDER,
    ACCEPTED,
    PICKED_UP,
    DELIVERED,
    COMPLETED,
    CANCELLED
}
