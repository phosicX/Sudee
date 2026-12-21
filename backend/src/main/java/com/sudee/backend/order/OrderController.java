package com.sudee.backend.order;

import com.sudee.backend.common.ApiResponse;
import com.sudee.backend.common.PageData;
import com.sudee.backend.rider.RiderService;
import com.sudee.backend.security.AuthUser;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/orders")
public class OrderController {

    private final OrderService orderService;
    private final RiderService riderService;

    public OrderController(OrderService orderService, RiderService riderService) {
        this.orderService = orderService;
        this.riderService = riderService;
    }

    @PostMapping("/quote")
    @PreAuthorize("hasRole('SENDER')")
    public ApiResponse<QuoteData> quote(@Valid @RequestBody QuoteRequest request) {
        return ApiResponse.ok(orderService.quote(request));
    }

    @PostMapping
    @PreAuthorize("hasRole('SENDER')")
    public ApiResponse<OrderDto> create(
            @AuthenticationPrincipal AuthUser user,
            @Valid @RequestBody CreateOrderRequest request) {
        return ApiResponse.ok(orderService.create(user, request));
    }

    @GetMapping
    public ApiResponse<PageData<OrderDto>> list(
            @AuthenticationPrincipal AuthUser user,
            @RequestParam(required = false) OrderStatus status,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ApiResponse.ok(orderService.list(user, status, page, size));
    }

    @GetMapping("/{id}")
    public ApiResponse<OrderDto> get(
            @AuthenticationPrincipal AuthUser user,
            @PathVariable Long id) {
        return ApiResponse.ok(orderService.get(user, id));
    }

    @PostMapping("/{id}/pay")
    @PreAuthorize("hasRole('SENDER')")
    public ApiResponse<OrderDto> pay(
            @AuthenticationPrincipal AuthUser user,
            @PathVariable Long id) {
        return ApiResponse.ok(orderService.pay(user, id));
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasRole('SENDER')")
    public ApiResponse<OrderDto> cancel(
            @AuthenticationPrincipal AuthUser user,
            @PathVariable Long id,
            @Valid @RequestBody(required = false) CancelOrderRequest request) {
        return ApiResponse.ok(orderService.cancel(user, id, request));
    }

    @PostMapping("/{id}/confirm")
    @PreAuthorize("hasRole('SENDER')")
    public ApiResponse<OrderDto> confirm(
            @AuthenticationPrincipal AuthUser user,
            @PathVariable Long id) {
        return ApiResponse.ok(orderService.confirm(user, id));
    }

    @PostMapping("/{id}/grab")
    @PreAuthorize("hasRole('RIDER')")
    public ApiResponse<OrderDto> grab(
            @AuthenticationPrincipal AuthUser user,
            @PathVariable Long id) {
        return ApiResponse.ok(riderService.grab(user, id));
    }

    @PostMapping("/{id}/pickup")
    @PreAuthorize("hasRole('RIDER')")
    public ApiResponse<OrderDto> pickup(
            @AuthenticationPrincipal AuthUser user,
            @PathVariable Long id) {
        return ApiResponse.ok(riderService.pickup(user, id));
    }

    @PostMapping("/{id}/deliver")
    @PreAuthorize("hasRole('RIDER')")
    public ApiResponse<OrderDto> deliver(
            @AuthenticationPrincipal AuthUser user,
            @PathVariable Long id) {
        return ApiResponse.ok(riderService.deliver(user, id));
    }
}
