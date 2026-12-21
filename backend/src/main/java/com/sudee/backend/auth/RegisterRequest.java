package com.sudee.backend.auth;

import com.sudee.backend.user.Role;
import com.sudee.backend.user.SenderType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank(message = "手机号不能为空")
        @Pattern(regexp = "^1[3-9]\\d{9}$", message = "手机号格式不正确")
        String phone,

        @NotBlank(message = "密码不能为空")
        @Size(min = 6, max = 32, message = "密码长度必须为 6–32 位")
        String password,

        @NotBlank(message = "昵称不能为空")
        @Size(min = 1, max = 50, message = "昵称长度必须为 1–50 个字符")
        String nickname,

        @NotNull(message = "角色不能为空")
        Role role,

        SenderType senderType) {
}
