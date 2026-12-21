package com.sudee.backend.auth;

import com.sudee.backend.common.ApiResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 仅用于测试角色鉴权：非管理员访问时返回 403 FORBIDDEN。
 */
@RestController
public class AdminOnlyTestController {

    @GetMapping("/api/v1/test/admin-only")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<String> adminOnly() {
        return ApiResponse.ok("allowed");
    }
}
