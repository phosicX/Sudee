package com.sudee.backend.user;

import com.sudee.backend.common.TimeFormat;

public record UserDto(
        Long id,
        String phone,
        String nickname,
        Role role,
        SenderType senderType,
        RiderStatus riderStatus,
        UserStatus status,
        String createdAt) {

    public static UserDto from(User user) {
        return new UserDto(
                user.getId(),
                user.getPhone(),
                user.getNickname(),
                user.getRole(),
                user.getSenderType(),
                user.getRiderStatus(),
                user.getStatus(),
                TimeFormat.format(user.getCreatedAt()));
    }
}
