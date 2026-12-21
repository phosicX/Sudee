package com.sudee.backend.admin;

import com.sudee.backend.user.UserStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateUserStatusRequest(
        @NotNull(message = "账号状态不能为空")
        UserStatus status) {
}
