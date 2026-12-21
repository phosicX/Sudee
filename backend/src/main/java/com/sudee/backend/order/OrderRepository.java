package com.sudee.backend.order;

import com.sudee.backend.user.User;
import java.time.LocalDateTime;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrderRepository extends JpaRepository<Order, Long> {

    Page<Order> findBySender_Id(Long senderId, Pageable pageable);

    Page<Order> findBySender_IdAndStatus(Long senderId, OrderStatus status, Pageable pageable);

    Page<Order> findByRider_Id(Long riderId, Pageable pageable);

    Page<Order> findByRider_IdAndStatus(Long riderId, OrderStatus status, Pageable pageable);

    Page<Order> findByStatus(OrderStatus status, Pageable pageable);

    long countByStatus(OrderStatus status);

    @Query("select coalesce(sum(o.totalAmount), 0) from Order o where o.paymentStatus = :status")
    long sumTotalAmountByPaymentStatus(@Param("status") PaymentStatus status);

    @Query("""
            select o.id as id, o.status as status,
                   o.pickupDistrict.id as pickupDistrictId, o.pickupDistrict.name as pickupDistrictName,
                   o.deliveryDistrict.id as deliveryDistrictId, o.deliveryDistrict.name as deliveryDistrictName,
                   o.distanceKm as distanceKm, o.weightKg as weightKg,
                   o.itemCategory as itemCategory, o.itemDescription as itemDescription,
                   o.expectedPickupTime as expectedPickupTime, o.totalAmount as totalAmount,
                   o.createdAt as createdAt
            from Order o
            where o.status = :status
            """)
    Page<OrderHallProjection> findHallProjections(
            @Param("status") OrderStatus status,
            Pageable pageable);

    @Query("select count(o) from Order o where o.rider.id = :riderId and o.status = :status")
    long countByRiderIdAndStatus(@Param("riderId") Long riderId, @Param("status") OrderStatus status);

    @Query("select coalesce(sum(o.totalAmount), 0) from Order o where o.rider.id = :riderId and o.status = :status")
    long sumTotalAmountByRiderIdAndStatus(@Param("riderId") Long riderId, @Param("status") OrderStatus status);

    default int payOrder(Long id, LocalDateTime now) {
        return payOrderUpdate(id, OrderStatus.PENDING_PAYMENT, OrderStatus.WAITING_RIDER,
                PaymentStatus.UNPAID, PaymentStatus.PAID, now);
    }

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            update Order o
            set o.status = :nextStatus, o.paymentStatus = :nextPaymentStatus,
                o.paidAt = :now, o.updatedAt = :now
            where o.id = :id and o.status = :expectedStatus and o.paymentStatus = :expectedPaymentStatus
            """)
    int payOrderUpdate(
            @Param("id") Long id,
            @Param("expectedStatus") OrderStatus expectedStatus,
            @Param("nextStatus") OrderStatus nextStatus,
            @Param("expectedPaymentStatus") PaymentStatus expectedPaymentStatus,
            @Param("nextPaymentStatus") PaymentStatus nextPaymentStatus,
            @Param("now") LocalDateTime now);

    default int grabOrder(Long id, User rider, LocalDateTime now) {
        return grabOrderUpdate(id, rider, OrderStatus.WAITING_RIDER, OrderStatus.ACCEPTED, now);
    }

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            update Order o
            set o.rider = :rider, o.status = :nextStatus, o.acceptedAt = :now, o.updatedAt = :now
            where o.id = :id and o.status = :expectedStatus
            """)
    int grabOrderUpdate(
            @Param("id") Long id,
            @Param("rider") User rider,
            @Param("expectedStatus") OrderStatus expectedStatus,
            @Param("nextStatus") OrderStatus nextStatus,
            @Param("now") LocalDateTime now);

    default int pickupOrder(Long id, Long riderId, LocalDateTime now) {
        return pickupOrderUpdate(id, riderId, OrderStatus.ACCEPTED, OrderStatus.PICKED_UP, now);
    }

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            update Order o
            set o.status = :nextStatus, o.pickedUpAt = :now, o.updatedAt = :now
            where o.id = :id and o.rider.id = :riderId and o.status = :expectedStatus
            """)
    int pickupOrderUpdate(
            @Param("id") Long id,
            @Param("riderId") Long riderId,
            @Param("expectedStatus") OrderStatus expectedStatus,
            @Param("nextStatus") OrderStatus nextStatus,
            @Param("now") LocalDateTime now);

    default int deliverOrder(Long id, Long riderId, LocalDateTime now) {
        return deliverOrderUpdate(id, riderId, OrderStatus.PICKED_UP, OrderStatus.DELIVERED, now);
    }

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            update Order o
            set o.status = :nextStatus, o.deliveredAt = :now, o.updatedAt = :now
            where o.id = :id and o.rider.id = :riderId and o.status = :expectedStatus
            """)
    int deliverOrderUpdate(
            @Param("id") Long id,
            @Param("riderId") Long riderId,
            @Param("expectedStatus") OrderStatus expectedStatus,
            @Param("nextStatus") OrderStatus nextStatus,
            @Param("now") LocalDateTime now);

    default int confirmOrder(Long id, Long senderId, LocalDateTime now) {
        return confirmOrderUpdate(id, senderId, OrderStatus.DELIVERED, OrderStatus.COMPLETED, now);
    }

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            update Order o
            set o.status = :nextStatus, o.completedAt = :now, o.updatedAt = :now
            where o.id = :id and o.sender.id = :senderId and o.status = :expectedStatus
            """)
    int confirmOrderUpdate(
            @Param("id") Long id,
            @Param("senderId") Long senderId,
            @Param("expectedStatus") OrderStatus expectedStatus,
            @Param("nextStatus") OrderStatus nextStatus,
            @Param("now") LocalDateTime now);

    default int cancelUnpaidOrder(Long id, Long senderId, User cancelledBy, String reason, LocalDateTime now) {
        return cancelUnpaidOrderUpdate(id, senderId, cancelledBy, reason,
                OrderStatus.PENDING_PAYMENT, OrderStatus.CANCELLED, PaymentStatus.UNPAID, now);
    }

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            update Order o
            set o.status = :nextStatus, o.cancelledAt = :now, o.cancelledBy = :cancelledBy,
                o.cancelReason = :reason, o.updatedAt = :now
            where o.id = :id and o.sender.id = :senderId and o.status = :expectedStatus
              and o.paymentStatus = :expectedPaymentStatus
            """)
    int cancelUnpaidOrderUpdate(
            @Param("id") Long id,
            @Param("senderId") Long senderId,
            @Param("cancelledBy") User cancelledBy,
            @Param("reason") String reason,
            @Param("expectedStatus") OrderStatus expectedStatus,
            @Param("nextStatus") OrderStatus nextStatus,
            @Param("expectedPaymentStatus") PaymentStatus expectedPaymentStatus,
            @Param("now") LocalDateTime now);

    default int cancelPaidOrder(Long id, Long senderId, User cancelledBy, String reason, LocalDateTime now) {
        return cancelPaidOrderUpdate(id, senderId, cancelledBy, reason,
                OrderStatus.WAITING_RIDER, OrderStatus.CANCELLED,
                PaymentStatus.PAID, PaymentStatus.REFUNDED, now);
    }

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            update Order o
            set o.status = :nextStatus, o.paymentStatus = :nextPaymentStatus, o.refundedAt = :now,
                o.cancelledAt = :now, o.cancelledBy = :cancelledBy, o.cancelReason = :reason, o.updatedAt = :now
            where o.id = :id and o.sender.id = :senderId and o.status = :expectedStatus
              and o.paymentStatus = :expectedPaymentStatus
            """)
    int cancelPaidOrderUpdate(
            @Param("id") Long id,
            @Param("senderId") Long senderId,
            @Param("cancelledBy") User cancelledBy,
            @Param("reason") String reason,
            @Param("expectedStatus") OrderStatus expectedStatus,
            @Param("nextStatus") OrderStatus nextStatus,
            @Param("expectedPaymentStatus") PaymentStatus expectedPaymentStatus,
            @Param("nextPaymentStatus") PaymentStatus nextPaymentStatus,
            @Param("now") LocalDateTime now);

    default int cancelUnpaidByAdminOrder(
            Long id, OrderStatus expectedStatus, User cancelledBy, String reason, LocalDateTime now) {
        return cancelUnpaidByAdminOrderUpdate(id, expectedStatus, OrderStatus.CANCELLED,
                cancelledBy, reason, PaymentStatus.UNPAID, now);
    }

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            update Order o
            set o.status = :nextStatus, o.cancelledAt = :now, o.cancelledBy = :cancelledBy,
                o.cancelReason = :reason, o.updatedAt = :now
            where o.id = :id and o.status = :expectedStatus and o.paymentStatus = :expectedPaymentStatus
            """)
    int cancelUnpaidByAdminOrderUpdate(
            @Param("id") Long id,
            @Param("expectedStatus") OrderStatus expectedStatus,
            @Param("nextStatus") OrderStatus nextStatus,
            @Param("cancelledBy") User cancelledBy,
            @Param("reason") String reason,
            @Param("expectedPaymentStatus") PaymentStatus expectedPaymentStatus,
            @Param("now") LocalDateTime now);

    default int cancelPaidByAdminOrder(
            Long id, OrderStatus expectedStatus, User cancelledBy, String reason, LocalDateTime now) {
        return cancelPaidByAdminOrderUpdate(id, expectedStatus, OrderStatus.CANCELLED,
                PaymentStatus.PAID, PaymentStatus.REFUNDED, cancelledBy, reason, now);
    }

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            update Order o
            set o.status = :nextStatus, o.paymentStatus = :nextPaymentStatus, o.refundedAt = :now,
                o.cancelledAt = :now, o.cancelledBy = :cancelledBy, o.cancelReason = :reason, o.updatedAt = :now
            where o.id = :id and o.status = :expectedStatus and o.paymentStatus = :expectedPaymentStatus
            """)
    int cancelPaidByAdminOrderUpdate(
            @Param("id") Long id,
            @Param("expectedStatus") OrderStatus expectedStatus,
            @Param("nextStatus") OrderStatus nextStatus,
            @Param("expectedPaymentStatus") PaymentStatus expectedPaymentStatus,
            @Param("nextPaymentStatus") PaymentStatus nextPaymentStatus,
            @Param("cancelledBy") User cancelledBy,
            @Param("reason") String reason,
            @Param("now") LocalDateTime now);
}
