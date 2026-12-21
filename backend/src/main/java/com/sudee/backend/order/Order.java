package com.sudee.backend.order;

import com.sudee.backend.district.District;
import com.sudee.backend.user.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "orders")
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sender_id", nullable = false)
    private User sender;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "rider_id")
    private User rider;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "pickup_district_id", nullable = false)
    private District pickupDistrict;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "delivery_district_id", nullable = false)
    private District deliveryDistrict;

    @Column(name = "pickup_address", nullable = false, length = 200)
    private String pickupAddress;

    @Column(name = "pickup_contact", nullable = false, length = 50)
    private String pickupContact;

    @Column(name = "pickup_phone", nullable = false, length = 20)
    private String pickupPhone;

    @Column(name = "delivery_address", nullable = false, length = 200)
    private String deliveryAddress;

    @Column(name = "receiver_name", nullable = false, length = 50)
    private String receiverName;

    @Column(name = "receiver_phone", nullable = false, length = 20)
    private String receiverPhone;

    @Column(name = "expected_pickup_time")
    private LocalDateTime expectedPickupTime;

    @Enumerated(EnumType.STRING)
    @Column(name = "item_category", nullable = false, length = 20)
    private ItemCategory itemCategory;

    @Column(name = "item_description", nullable = false, length = 200)
    private String itemDescription;

    @Column(name = "weight_kg", nullable = false, precision = 5, scale = 2)
    private BigDecimal weightKg;

    @Column(name = "note", length = 200)
    private String note;

    @Column(name = "distance_km", nullable = false)
    private int distanceKm;

    @Column(name = "distance_fee", nullable = false)
    private int distanceFee;

    @Column(name = "weight_fee", nullable = false)
    private int weightFee;

    @Column(name = "total_amount", nullable = false)
    private int totalAmount;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private OrderStatus status;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_status", nullable = false, length = 20)
    private PaymentStatus paymentStatus;

    @Column(name = "paid_at")
    private LocalDateTime paidAt;

    @Column(name = "refunded_at")
    private LocalDateTime refundedAt;

    @Column(name = "accepted_at")
    private LocalDateTime acceptedAt;

    @Column(name = "picked_up_at")
    private LocalDateTime pickedUpAt;

    @Column(name = "delivered_at")
    private LocalDateTime deliveredAt;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    @Column(name = "cancelled_at")
    private LocalDateTime cancelledAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cancelled_by")
    private User cancelledBy;

    @Column(name = "cancel_reason", length = 200)
    private String cancelReason;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    protected Order() {
    }

    public Order(
            User sender,
            District pickupDistrict,
            District deliveryDistrict,
            String pickupAddress,
            String pickupContact,
            String pickupPhone,
            String deliveryAddress,
            String receiverName,
            String receiverPhone,
            ItemCategory itemCategory,
            String itemDescription,
            BigDecimal weightKg,
            LocalDateTime expectedPickupTime,
            String note,
            int distanceKm,
            int distanceFee,
            int weightFee,
            int totalAmount,
            LocalDateTime now) {
        this.sender = sender;
        this.pickupDistrict = pickupDistrict;
        this.deliveryDistrict = deliveryDistrict;
        this.pickupAddress = pickupAddress;
        this.pickupContact = pickupContact;
        this.pickupPhone = pickupPhone;
        this.deliveryAddress = deliveryAddress;
        this.receiverName = receiverName;
        this.receiverPhone = receiverPhone;
        this.itemCategory = itemCategory;
        this.itemDescription = itemDescription;
        this.weightKg = weightKg;
        this.expectedPickupTime = expectedPickupTime;
        this.note = note;
        this.distanceKm = distanceKm;
        this.distanceFee = distanceFee;
        this.weightFee = weightFee;
        this.totalAmount = totalAmount;
        this.status = OrderStatus.PENDING_PAYMENT;
        this.paymentStatus = PaymentStatus.UNPAID;
        this.createdAt = now;
        this.updatedAt = now;
    }

    public Long getId() {
        return id;
    }

    public User getSender() {
        return sender;
    }

    public User getRider() {
        return rider;
    }

    public District getPickupDistrict() {
        return pickupDistrict;
    }

    public District getDeliveryDistrict() {
        return deliveryDistrict;
    }

    public String getPickupAddress() {
        return pickupAddress;
    }

    public String getPickupContact() {
        return pickupContact;
    }

    public String getPickupPhone() {
        return pickupPhone;
    }

    public String getDeliveryAddress() {
        return deliveryAddress;
    }

    public String getReceiverName() {
        return receiverName;
    }

    public String getReceiverPhone() {
        return receiverPhone;
    }

    public LocalDateTime getExpectedPickupTime() {
        return expectedPickupTime;
    }

    public ItemCategory getItemCategory() {
        return itemCategory;
    }

    public String getItemDescription() {
        return itemDescription;
    }

    public BigDecimal getWeightKg() {
        return weightKg;
    }

    public String getNote() {
        return note;
    }

    public int getDistanceKm() {
        return distanceKm;
    }

    public int getDistanceFee() {
        return distanceFee;
    }

    public int getWeightFee() {
        return weightFee;
    }

    public int getTotalAmount() {
        return totalAmount;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public PaymentStatus getPaymentStatus() {
        return paymentStatus;
    }

    public LocalDateTime getPaidAt() {
        return paidAt;
    }

    public LocalDateTime getRefundedAt() {
        return refundedAt;
    }

    public LocalDateTime getAcceptedAt() {
        return acceptedAt;
    }

    public LocalDateTime getPickedUpAt() {
        return pickedUpAt;
    }

    public LocalDateTime getDeliveredAt() {
        return deliveredAt;
    }

    public LocalDateTime getCompletedAt() {
        return completedAt;
    }

    public LocalDateTime getCancelledAt() {
        return cancelledAt;
    }

    public User getCancelledBy() {
        return cancelledBy;
    }

    public String getCancelReason() {
        return cancelReason;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public boolean isOwnedBy(Long userId) {
        return sender.getId().equals(userId);
    }

    public boolean isAssignedTo(Long userId) {
        return rider != null && rider.getId().equals(userId);
    }
}
