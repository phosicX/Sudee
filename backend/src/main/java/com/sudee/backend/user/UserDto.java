package com.sudee.backend.user;

import java.time.format.DateTimeFormatter;

public record UserDto(
        Long id,
        String phone,
        String nickname,
        Role role,
        SenderType senderType,
        RiderStatus riderStatus,
        UserStatus status,
        String createdAt) {

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public static UserDto from(User user) {
        return new UserDto(
                user.getId(),
                user.getPhone(),
                user.getNickname(),
                user.getRole(),
                user.getSenderType(),
                user.getRiderStatus(),
                user.getStatus(),
                user.getCreatedAt() == null ? null : TIME_FORMAT.format(user.getCreatedAt()));
    }
}
