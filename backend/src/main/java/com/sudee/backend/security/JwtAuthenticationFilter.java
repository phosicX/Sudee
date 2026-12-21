package com.sudee.backend.security;

import com.sudee.backend.user.User;
import com.sudee.backend.user.UserRepository;
import com.sudee.backend.user.UserStatus;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * 解析 Authorization: Bearer &lt;JWT&gt;，校验账号存在且未被禁用后写入 SecurityContext。
 * 被禁用账号只记录请求属性，由 AuthenticationEntryPoint 统一输出 403 ACCOUNT_DISABLED。
 */
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    public static final String ACCOUNT_DISABLED_ATTRIBUTE = "sudee.accountDisabled";

    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtService jwtService;
    private final UserRepository userRepository;

    public JwtAuthenticationFilter(JwtService jwtService, UserRepository userRepository) {
        this.jwtService = jwtService;
        this.userRepository = userRepository;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header != null && header.startsWith(BEARER_PREFIX)) {
            String token = header.substring(BEARER_PREFIX.length()).trim();
            if (!token.isEmpty()) {
                authenticate(request, token);
            }
        }
        filterChain.doFilter(request, response);
    }

    private void authenticate(HttpServletRequest request, String token) {
        Long userId;
        try {
            userId = jwtService.parseUserId(token);
        } catch (JwtException | IllegalArgumentException exception) {
            return;
        }

        User user = userRepository.findById(userId).orElse(null);
        if (user == null) {
            return;
        }
        if (user.getStatus() == UserStatus.DISABLED) {
            request.setAttribute(ACCOUNT_DISABLED_ATTRIBUTE, Boolean.TRUE);
            return;
        }

        AuthUser principal = AuthUser.from(user);
        UsernamePasswordAuthenticationToken authentication =
                UsernamePasswordAuthenticationToken.authenticated(principal, null, principal.authorities());
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }
}
