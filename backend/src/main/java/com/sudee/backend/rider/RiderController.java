package com.sudee.backend.rider;

import com.sudee.backend.common.ApiResponse;
import com.sudee.backend.common.PageData;
import com.sudee.backend.order.OrderHallItemDto;
import com.sudee.backend.security.AuthUser;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/riders")
public class RiderController {

    private final RiderService riderService;

    public RiderController(RiderService riderService) {
        this.riderService = riderService;
    }

    @GetMapping("/hall")
    @PreAuthorize("hasRole('RIDER')")
    public ApiResponse<PageData<OrderHallItemDto>> hall(
            @AuthenticationPrincipal AuthUser user,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ApiResponse.ok(riderService.hall(user, page, size));
    }

    @GetMapping("/me/earnings")
    @PreAuthorize("hasRole('RIDER')")
    public ApiResponse<EarningsData> earnings(@AuthenticationPrincipal AuthUser user) {
        return ApiResponse.ok(riderService.earnings(user));
    }
}
