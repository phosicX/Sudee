package com.sudee.backend.order;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AdminCancelOrderRequest(
        @NotBlank(message = "取消原因不能为空")
        @Size(max = 200, message = "取消原因最多 200 个字符")
        String reason) {
}
