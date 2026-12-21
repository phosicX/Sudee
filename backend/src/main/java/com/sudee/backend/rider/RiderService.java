package com.sudee.backend.rider;

import com.sudee.backend.common.ApiException;
import com.sudee.backend.common.ErrorCode;
import com.sudee.backend.common.PageData;
import com.sudee.backend.common.PageSupport;
import com.sudee.backend.common.TimeFormat;
import com.sudee.backend.order.Order;
import com.sudee.backend.order.OrderDto;
import com.sudee.backend.order.OrderHallItemDto;
import com.sudee.backend.order.OrderRepository;
import com.sudee.backend.order.OrderStatus;
import com.sudee.backend.security.AuthUser;
import com.sudee.backend.user.RiderStatus;
import com.sudee.backend.user.Role;
import com.sudee.backend.user.User;
import com.sudee.backend.user.UserRepository;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RiderService {

    private final OrderRepository orderRepository;
    private final UserRepository userRepository;

    public RiderService(OrderRepository orderRepository, UserRepository userRepository) {
        this.orderRepository = orderRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public PageData<OrderHallItemDto> hall(AuthUser user, int page, int size) {
        requireApproved(user);
        Pageable pageable = PageSupport.pageable(page, size,
                Sort.by(Sort.Direction.ASC, "createdAt", "id"));
        return PageSupport.toPageData(
                orderRepository.findByStatus(OrderStatus.WAITING_RIDER, pageable),
                OrderHallItemDto::from);
    }

    @Transactional
    public OrderDto grab(AuthUser user, Long id) {
        requireApproved(user);
        findOrder(id);
        User rider = userRepository.findById(user.id())
                .orElseThrow(() -> new ApiException(ErrorCode.USER_NOT_FOUND));
        int updated = orderRepository.grabOrder(id, rider, TimeFormat.now());
        if (updated == 0) {
            throw new ApiException(ErrorCode.ORDER_ALREADY_TAKEN);
        }
        return OrderDto.from(findOrder(id));
    }

    @Transactional
    public OrderDto pickup(AuthUser user, Long id) {
        requireRider(user);
        Order order = findOrder(id);
        requireAssignedRider(order, user);
        int updated = orderRepository.pickupOrder(id, user.id(), TimeFormat.now());
        if (updated == 0) {
            throw new ApiException(ErrorCode.ORDER_STATE_CONFLICT);
        }
        return OrderDto.from(findOrder(id));
    }

    @Transactional
    public OrderDto deliver(AuthUser user, Long id) {
        requireRider(user);
        Order order = findOrder(id);
        requireAssignedRider(order, user);
        int updated = orderRepository.deliverOrder(id, user.id(), TimeFormat.now());
        if (updated == 0) {
            throw new ApiException(ErrorCode.ORDER_STATE_CONFLICT);
        }
        return OrderDto.from(findOrder(id));
    }

    @Transactional(readOnly = true)
    public EarningsData earnings(AuthUser user) {
        requireRider(user);
        if (user.riderStatus() != RiderStatus.APPROVED) {
            return new EarningsData(0, 0);
        }
        long completedOrderCount = orderRepository.countByRiderIdAndStatus(user.id(), OrderStatus.COMPLETED);
        long totalEarnings = orderRepository.sumTotalAmountByRiderIdAndStatus(user.id(), OrderStatus.COMPLETED);
        return new EarningsData(completedOrderCount, totalEarnings);
    }

    private void requireRider(AuthUser user) {
        if (user.role() != Role.RIDER) {
            throw new ApiException(ErrorCode.FORBIDDEN);
        }
    }

    private void requireApproved(AuthUser user) {
        requireRider(user);
        if (user.riderStatus() != RiderStatus.APPROVED) {
            throw new ApiException(ErrorCode.RIDER_NOT_APPROVED);
        }
    }

    private void requireAssignedRider(Order order, AuthUser user) {
        if (order.getRider() == null || !order.getRider().getId().equals(user.id())) {
            throw new ApiException(ErrorCode.FORBIDDEN);
        }
    }

    private Order findOrder(Long id) {
        return orderRepository.findById(id)
                .orElseThrow(() -> new ApiException(ErrorCode.ORDER_NOT_FOUND));
    }
}
