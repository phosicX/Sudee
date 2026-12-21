package com.sudee.backend.admin;

import com.sudee.backend.common.ApiResponse;
import com.sudee.backend.common.PageData;
import com.sudee.backend.order.AdminCancelOrderRequest;
import com.sudee.backend.order.OrderDto;
import com.sudee.backend.order.OrderService;
import com.sudee.backend.order.OrderStatus;
import com.sudee.backend.security.AuthUser;
import com.sudee.backend.user.RiderStatus;
import com.sudee.backend.user.Role;
import com.sudee.backend.user.UserDto;
import com.sudee.backend.user.UserStatus;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final AdminUserService adminUserService;
    private final OrderService orderService;
    private final AdminStatsService adminStatsService;

    public AdminController(
            AdminUserService adminUserService,
            OrderService orderService,
            AdminStatsService adminStatsService) {
        this.adminUserService = adminUserService;
        this.orderService = orderService;
        this.adminStatsService = adminStatsService;
    }

    @GetMapping("/users")
    public ApiResponse<PageData<UserDto>> listUsers(
            @RequestParam(required = false) Role role,
            @RequestParam(required = false) UserStatus status,
            @RequestParam(required = false) RiderStatus riderStatus,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ApiResponse.ok(adminUserService.list(role, status, riderStatus, keyword, page, size));
    }

    @PatchMapping("/users/{id}/status")
    public ApiResponse<UserDto> updateUserStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateUserStatusRequest request) {
        return ApiResponse.ok(adminUserService.updateStatus(id, request.status()));
    }

    @PatchMapping("/riders/{id}/review")
    public ApiResponse<UserDto> reviewRider(
            @PathVariable Long id,
            @Valid @RequestBody ReviewRiderRequest request) {
        return ApiResponse.ok(adminUserService.reviewRider(id, request.decision()));
    }

    @GetMapping("/orders")
    public ApiResponse<PageData<OrderDto>> listOrders(
            @RequestParam(required = false) OrderStatus status,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ApiResponse.ok(orderService.adminList(status, page, size));
    }

    @PostMapping("/orders/{id}/cancel")
    public ApiResponse<OrderDto> cancelOrder(
            @AuthenticationPrincipal AuthUser admin,
            @PathVariable Long id,
            @Valid @RequestBody AdminCancelOrderRequest request) {
        return ApiResponse.ok(orderService.adminCancel(admin, id, request));
    }

    @GetMapping("/stats")
    public ApiResponse<AdminStatsData> stats() {
        return ApiResponse.ok(adminStatsService.stats());
    }
}
