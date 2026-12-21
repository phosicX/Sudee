package com.sudee.backend.admin;

import com.sudee.backend.user.RiderStatus;
import jakarta.validation.constraints.NotNull;

public record ReviewRiderRequest(
        @NotNull(message = "审核决定不能为空")
        RiderStatus decision) {
}
