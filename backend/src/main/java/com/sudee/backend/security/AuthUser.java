package com.sudee.backend.security;

import com.sudee.backend.user.Role;
import com.sudee.backend.user.RiderStatus;
import com.sudee.backend.user.User;
import com.sudee.backend.user.UserStatus;
import java.util.Collection;
import java.util.List;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

/**
 * 已通过 JWT 校验的当前账号，作为 Spring Security 的 principal。
 */
public record AuthUser(
        Long id,
        Role role,
        UserStatus status,
        RiderStatus riderStatus) {

    public static AuthUser from(User user) {
        return new AuthUser(
                user.getId(),
                user.getRole(),
                user.getStatus(),
                user.getRiderStatus());
    }

    public Collection<? extends GrantedAuthority> authorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }
}
