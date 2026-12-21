package com.sudee.backend.order;

import com.sudee.backend.common.ApiException;
import com.sudee.backend.common.ErrorCode;
import com.sudee.backend.common.PageData;
import com.sudee.backend.common.PageSupport;
import com.sudee.backend.common.TimeFormat;
import com.sudee.backend.district.District;
import com.sudee.backend.district.DistrictRepository;
import com.sudee.backend.security.AuthUser;
import com.sudee.backend.user.Role;
import com.sudee.backend.user.User;
import com.sudee.backend.user.UserRepository;
import java.time.LocalDateTime;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final UserRepository userRepository;
    private final DistrictRepository districtRepository;
    private final PricingService pricingService;

    public OrderService(
            OrderRepository orderRepository,
            UserRepository userRepository,
            DistrictRepository districtRepository,
            PricingService pricingService) {
        this.orderRepository = orderRepository;
        this.userRepository = userRepository;
        this.districtRepository = districtRepository;
        this.pricingService = pricingService;
    }

    @Transactional(readOnly = true)
    public QuoteData quote(QuoteRequest request) {
        District pickup = findDistrict(request.pickupDistrictId());
        District delivery = findDistrict(request.deliveryDistrictId());
        return pricingService.quote(pickup, delivery, request.weightKg());
    }

    @Transactional
    public OrderDto create(AuthUser user, CreateOrderRequest request) {
        requireSender(user);
        District pickup = findDistrict(request.pickupDistrictId());
        District delivery = findDistrict(request.deliveryDistrictId());
        User sender = userRepository.findById(user.id())
                .orElseThrow(() -> new ApiException(ErrorCode.USER_NOT_FOUND));

        LocalDateTime now = TimeFormat.now();
        LocalDateTime expectedPickupTime = parseExpectedPickupTime(request.expectedPickupTime(), now);
        QuoteData quote = pricingService.quote(pickup, delivery, request.weightKg());

        Order order = new Order(
                sender,
                pickup,
                delivery,
                request.pickupAddress(),
                request.pickupContact(),
                request.pickupPhone(),
                request.deliveryAddress(),
                request.receiverName(),
                request.receiverPhone(),
                request.itemCategory(),
                request.itemDescription(),
                request.weightKg(),
                expectedPickupTime,
                request.note(),
                quote.distanceKm(),
                quote.distanceFee(),
                quote.weightFee(),
                quote.totalAmount(),
                now);
        return OrderDto.from(orderRepository.saveAndFlush(order));
    }

    @Transactional(readOnly = true)
    public PageData<OrderDto> list(AuthUser user, OrderStatus status, int page, int size) {
        Pageable pageable = PageSupport.pageable(page, size,
                Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id")));
        Page<Order> orders;
        if (user.role() == Role.SENDER) {
            orders = status == null
                    ? orderRepository.findBySender_Id(user.id(), pageable)
                    : orderRepository.findBySender_IdAndStatus(user.id(), status, pageable);
        } else if (user.role() == Role.RIDER) {
            orders = status == null
                    ? orderRepository.findByRider_Id(user.id(), pageable)
                    : orderRepository.findByRider_IdAndStatus(user.id(), status, pageable);
        } else {
            throw new ApiException(ErrorCode.FORBIDDEN);
        }
        return PageSupport.toPageData(orders, OrderDto::from);
    }

    @Transactional(readOnly = true)
    public OrderDto get(AuthUser user, Long id) {
        Order order = findOrder(id);
        if (!canView(user, order)) {
            throw new ApiException(ErrorCode.FORBIDDEN);
        }
        return OrderDto.from(order);
    }

    @Transactional
    public OrderDto pay(AuthUser user, Long id) {
        requireSender(user);
        Order order = findOrder(id);
        requireOwnership(order, user);
        if (order.getPaymentStatus() == PaymentStatus.REFUNDED || order.getStatus() == OrderStatus.CANCELLED) {
            throw new ApiException(ErrorCode.ORDER_STATE_CONFLICT);
        }
        if (order.getPaymentStatus() == PaymentStatus.PAID) {
            return OrderDto.from(order);
        }

        int updated = orderRepository.payOrder(id, TimeFormat.now());
        if (updated == 0) {
            Order latest = findOrder(id);
            if (latest.getPaymentStatus() == PaymentStatus.PAID
                    && latest.getStatus() != OrderStatus.CANCELLED) {
                return OrderDto.from(latest);
            }
            throw new ApiException(ErrorCode.ORDER_STATE_CONFLICT);
        }
        return OrderDto.from(findOrder(id));
    }

    @Transactional
    public OrderDto cancel(AuthUser user, Long id, CancelOrderRequest request) {
        requireSender(user);
        Order order = findOrder(id);
        requireOwnership(order, user);
        String reason = request == null || request.reason() == null || request.reason().isBlank()
                ? null
                : request.reason();
        LocalDateTime now = TimeFormat.now();

        int updated;
        if (order.getStatus() == OrderStatus.PENDING_PAYMENT
                && order.getPaymentStatus() == PaymentStatus.UNPAID) {
            updated = orderRepository.cancelUnpaidOrder(id, user.id(), order.getSender(), reason, now);
        } else if (order.getStatus() == OrderStatus.WAITING_RIDER
                && order.getPaymentStatus() == PaymentStatus.PAID) {
            updated = orderRepository.cancelPaidOrder(id, user.id(), order.getSender(), reason, now);
        } else {
            throw new ApiException(ErrorCode.ORDER_STATE_CONFLICT);
        }
        if (updated == 0) {
            throw new ApiException(ErrorCode.ORDER_STATE_CONFLICT);
        }
        return OrderDto.from(findOrder(id));
    }

    @Transactional
    public OrderDto confirm(AuthUser user, Long id) {
        requireSender(user);
        Order order = findOrder(id);
        requireOwnership(order, user);
        int updated = orderRepository.confirmOrder(id, user.id(), TimeFormat.now());
        if (updated == 0) {
            throw new ApiException(ErrorCode.ORDER_STATE_CONFLICT);
        }
        return OrderDto.from(findOrder(id));
    }

    @Transactional(readOnly = true)
    public PageData<OrderDto> adminList(OrderStatus status, int page, int size) {
        Pageable pageable = PageSupport.pageable(page, size,
                Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id")));
        Page<Order> orders = status == null
                ? orderRepository.findAll(pageable)
                : orderRepository.findByStatus(status, pageable);
        return PageSupport.toPageData(orders, OrderDto::from);
    }

    @Transactional
    public OrderDto adminCancel(AuthUser admin, Long id, AdminCancelOrderRequest request) {
        if (admin.role() != Role.ADMIN) {
            throw new ApiException(ErrorCode.FORBIDDEN);
        }
        Order order = findOrder(id);
        if (order.getStatus() == OrderStatus.COMPLETED
                || order.getStatus() == OrderStatus.CANCELLED
                || order.getPaymentStatus() == PaymentStatus.REFUNDED) {
            throw new ApiException(ErrorCode.ORDER_STATE_CONFLICT);
        }
        String reason = request == null ? null : request.reason();
        if (reason == null || reason.isBlank()) {
            throw new ApiException(ErrorCode.VALIDATION_ERROR, "参数校验失败：取消原因不能为空");
        }
        User adminUser = userRepository.findById(admin.id())
                .orElseThrow(() -> new ApiException(ErrorCode.USER_NOT_FOUND));

        LocalDateTime now = TimeFormat.now();
        int updated;
        if (order.getPaymentStatus() == PaymentStatus.PAID) {
            updated = orderRepository.cancelPaidByAdminOrder(id, order.getStatus(), adminUser, reason, now);
        } else if (order.getPaymentStatus() == PaymentStatus.UNPAID) {
            updated = orderRepository.cancelUnpaidByAdminOrder(id, order.getStatus(), adminUser, reason, now);
        } else {
            throw new ApiException(ErrorCode.ORDER_STATE_CONFLICT);
        }
        if (updated == 0) {
            throw new ApiException(ErrorCode.ORDER_STATE_CONFLICT);
        }
        return OrderDto.from(findOrder(id));
    }

    private LocalDateTime parseExpectedPickupTime(String value, LocalDateTime now) {
        if (value == null) {
            return null;
        }
        LocalDateTime expectedPickupTime = TimeFormat.parse(value);
        if (!expectedPickupTime.isAfter(now)) {
            throw new ApiException(ErrorCode.VALIDATION_ERROR, "参数校验失败：预约取件时间必须晚于当前时间");
        }
        return expectedPickupTime;
    }

    private District findDistrict(Long id) {
        return districtRepository.findById(id)
                .orElseThrow(() -> new ApiException(ErrorCode.DISTRICT_NOT_FOUND));
    }

    private Order findOrder(Long id) {
        return orderRepository.findById(id)
                .orElseThrow(() -> new ApiException(ErrorCode.ORDER_NOT_FOUND));
    }

    private boolean canView(AuthUser user, Order order) {
        return switch (user.role()) {
            case ADMIN -> true;
            case SENDER -> order.isOwnedBy(user.id());
            case RIDER -> order.isAssignedTo(user.id());
        };
    }

    private void requireSender(AuthUser user) {
        if (user.role() != Role.SENDER) {
            throw new ApiException(ErrorCode.FORBIDDEN);
        }
    }

    private void requireOwnership(Order order, AuthUser user) {
        if (!order.isOwnedBy(user.id())) {
            throw new ApiException(ErrorCode.FORBIDDEN);
        }
    }
}
