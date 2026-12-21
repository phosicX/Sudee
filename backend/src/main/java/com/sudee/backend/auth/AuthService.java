package com.sudee.backend.auth;

import com.sudee.backend.common.ApiException;
import com.sudee.backend.common.ErrorCode;
import com.sudee.backend.security.JwtService;
import com.sudee.backend.user.RiderStatus;
import com.sudee.backend.user.Role;
import com.sudee.backend.user.User;
import com.sudee.backend.user.UserDto;
import com.sudee.backend.user.UserRepository;
import com.sudee.backend.user.UserStatus;
import java.time.LocalDateTime;
import java.time.ZoneId;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private static final ZoneId SHANGHAI = ZoneId.of("Asia/Shanghai");

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    public AuthData register(RegisterRequest request) {
        validateRegistration(request);
        if (userRepository.existsByPhone(request.phone())) {
            throw new ApiException(ErrorCode.PHONE_ALREADY_REGISTERED);
        }

        LocalDateTime now = LocalDateTime.now(SHANGHAI);
        User user = new User(
                request.phone(),
                passwordEncoder.encode(request.password()),
                request.nickname(),
                request.role(),
                request.role() == Role.SENDER ? request.senderType() : null,
                request.role() == Role.RIDER ? RiderStatus.PENDING : null,
                UserStatus.ACTIVE,
                now,
                now);
        try {
            user = userRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException exception) {
            // 并发注册同一手机号时由唯一索引兜底
            throw new ApiException(ErrorCode.PHONE_ALREADY_REGISTERED);
        }

        return new AuthData(jwtService.generateToken(user.getId()), UserDto.from(user));
    }

    public AuthData login(LoginRequest request) {
        User user = userRepository.findByPhone(request.phone())
                .orElseThrow(() -> new ApiException(ErrorCode.INVALID_CREDENTIALS));
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new ApiException(ErrorCode.INVALID_CREDENTIALS);
        }
        if (user.getStatus() == UserStatus.DISABLED) {
            throw new ApiException(ErrorCode.ACCOUNT_DISABLED);
        }
        return new AuthData(jwtService.generateToken(user.getId()), UserDto.from(user));
    }

    public UserDto me(Long userId) {
        return userRepository.findById(userId)
                .map(UserDto::from)
                .orElseThrow(() -> new ApiException(ErrorCode.USER_NOT_FOUND));
    }

    private void validateRegistration(RegisterRequest request) {
        if (request.role() == Role.ADMIN) {
            throw new ApiException(ErrorCode.VALIDATION_ERROR, "参数校验失败：不能注册管理员账号");
        }
        if (request.role() == Role.SENDER && request.senderType() == null) {
            throw new ApiException(ErrorCode.VALIDATION_ERROR, "参数校验失败：寄件人必须选择寄件人类型");
        }
        if (request.role() == Role.RIDER && request.senderType() != null) {
            throw new ApiException(ErrorCode.VALIDATION_ERROR, "参数校验失败：骑手不能传入寄件人类型");
        }
    }
}
