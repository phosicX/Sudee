package com.sudee.backend.admin;

import com.sudee.backend.order.OrderRepository;
import com.sudee.backend.order.OrderStatus;
import com.sudee.backend.order.PaymentStatus;
import com.sudee.backend.user.RiderStatus;
import com.sudee.backend.user.Role;
import com.sudee.backend.user.UserRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 平台统计口径见 docs/spec/product-spec.md 第 6.5 节。
 */
@Service
public class AdminStatsService {

    private final UserRepository userRepository;
    private final OrderRepository orderRepository;

    public AdminStatsService(UserRepository userRepository, OrderRepository orderRepository) {
        this.userRepository = userRepository;
        this.orderRepository = orderRepository;
    }

    @Transactional(readOnly = true)
    public AdminStatsData stats() {
        long senderCount = userRepository.countByRole(Role.SENDER);
        long riderApprovedCount = userRepository.countByRiderStatus(RiderStatus.APPROVED);
        long riderPendingCount = userRepository.countByRiderStatus(RiderStatus.PENDING);
        long orderTotalCount = orderRepository.count();

        Map<String, Long> orderStatusCounts = new LinkedHashMap<>();
        for (OrderStatus status : OrderStatus.values()) {
            orderStatusCounts.put(status.name(), orderRepository.countByStatus(status));
        }

        BigDecimal completionRate = orderTotalCount == 0
                ? BigDecimal.ZERO.setScale(4)
                : BigDecimal.valueOf(orderStatusCounts.get(OrderStatus.COMPLETED.name()))
                        .divide(BigDecimal.valueOf(orderTotalCount), 4, RoundingMode.HALF_UP);
        long totalTransactionAmount = orderRepository.sumTotalAmountByPaymentStatus(PaymentStatus.PAID);

        return new AdminStatsData(
                senderCount,
                riderApprovedCount,
                riderPendingCount,
                orderTotalCount,
                orderStatusCounts,
                completionRate,
                totalTransactionAmount);
    }
}
