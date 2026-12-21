package com.sudee.backend.security;

import com.sudee.backend.user.RiderStatus;
import com.sudee.backend.user.Role;
import com.sudee.backend.user.SenderType;
import com.sudee.backend.user.User;
import com.sudee.backend.user.UserStatus;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

/**
 * 已通过 JWT 校验的当前账号，作为 Spring Security 的 principal。
 */
public record AuthUser(
        Long id,
        String phone,
        String nickname,
        Role role,
        SenderType senderType,
        RiderStatus riderStatus,
        UserStatus status,
        LocalDateTime createdAt) {

    public static AuthUser from(User user) {
        return new AuthUser(
                user.getId(),
                user.getPhone(),
                user.getNickname(),
                user.getRole(),
                user.getSenderType(),
                user.getRiderStatus(),
                user.getStatus(),
                user.getCreatedAt());
    }

    public Collection<? extends GrantedAuthority> authorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }
}
