package com.sudee.backend.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.sudee.backend.common.ApiException;
import com.sudee.backend.common.ErrorCode;
import com.sudee.backend.security.JwtService;
import com.sudee.backend.user.RiderStatus;
import com.sudee.backend.user.Role;
import com.sudee.backend.user.SenderType;
import com.sudee.backend.user.User;
import com.sudee.backend.user.UserDto;
import com.sudee.backend.user.UserRepository;
import com.sudee.backend.user.UserStatus;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private AuthService authService;

    @Test
    void registerSenderCreatesActiveAccountWithSenderType() {
        when(userRepository.existsByPhone("13800000005")).thenReturn(false);
        when(passwordEncoder.encode("123456")).thenReturn("bcrypt-hash");
        when(userRepository.saveAndFlush(any(User.class))).thenAnswer(invocation -> {
            User user = invocation.getArgument(0);
            ReflectionTestUtils.setField(user, "id", 6L);
            return user;
        });
        when(jwtService.generateToken(6L)).thenReturn("jwt-token");

        AuthData result = authService.register(new RegisterRequest(
                "13800000005", "123456", "新用户", Role.SENDER, SenderType.INDIVIDUAL));

        assertThat(result.token()).isEqualTo("jwt-token");
        assertThat(result.user().id()).isEqualTo(6L);
        assertThat(result.user().phone()).isEqualTo("13800000005");
        assertThat(result.user().nickname()).isEqualTo("新用户");
        assertThat(result.user().role()).isEqualTo(Role.SENDER);
        assertThat(result.user().senderType()).isEqualTo(SenderType.INDIVIDUAL);
        assertThat(result.user().riderStatus()).isNull();
        assertThat(result.user().status()).isEqualTo(UserStatus.ACTIVE);
        assertThat(result.user().createdAt()).matches("\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2}");
        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).saveAndFlush(captor.capture());
        assertThat(captor.getValue().getPasswordHash()).isEqualTo("bcrypt-hash");
        assertThat(captor.getValue().getCreatedAt().toString())
                .matches("\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}.*");
    }

    @Test
    void registerRiderStartsPendingWithoutSenderType() {
        when(userRepository.existsByPhone("13800000006")).thenReturn(false);
        when(passwordEncoder.encode(anyString())).thenReturn("bcrypt-hash");
        when(userRepository.saveAndFlush(any(User.class))).thenAnswer(invocation -> {
            User user = invocation.getArgument(0);
            ReflectionTestUtils.setField(user, "id", 7L);
            return user;
        });
        when(jwtService.generateToken(7L)).thenReturn("rider-token");

        AuthData result = authService.register(new RegisterRequest(
                "13800000006", "123456", "新骑手", Role.RIDER, null));

        assertThat(result.token()).isEqualTo("rider-token");
        assertThat(result.user().role()).isEqualTo(Role.RIDER);
        assertThat(result.user().senderType()).isNull();
        assertThat(result.user().riderStatus()).isEqualTo(RiderStatus.PENDING);
        assertThat(result.user().status()).isEqualTo(UserStatus.ACTIVE);
    }

    @Test
    void registerSenderWithoutSenderTypeIsRejected() {
        ApiException exception = assertThrows(ApiException.class, () -> authService.register(
                new RegisterRequest("13800000005", "123456", "新用户", Role.SENDER, null)));

        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.VALIDATION_ERROR);
        verify(userRepository, never()).saveAndFlush(any(User.class));
    }

    @Test
    void registerRiderWithSenderTypeIsRejected() {
        ApiException exception = assertThrows(ApiException.class, () -> authService.register(
                new RegisterRequest("13800000006", "123456", "新骑手", Role.RIDER, SenderType.MERCHANT)));

        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.VALIDATION_ERROR);
        verify(userRepository, never()).saveAndFlush(any(User.class));
    }

    @Test
    void registerAdminIsRejected() {
        ApiException exception = assertThrows(ApiException.class, () -> authService.register(
                new RegisterRequest("13800000007", "123456", "管理员", Role.ADMIN, null)));

        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.VALIDATION_ERROR);
        verify(userRepository, never()).saveAndFlush(any(User.class));
    }

    @Test
    void registerDuplicatePhoneIsRejected() {
        when(userRepository.existsByPhone("13800000001")).thenReturn(true);

        ApiException exception = assertThrows(ApiException.class, () -> authService.register(
                new RegisterRequest("13800000001", "123456", "重复用户", Role.SENDER, SenderType.INDIVIDUAL)));

        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.PHONE_ALREADY_REGISTERED);
        verify(userRepository, never()).saveAndFlush(any(User.class));
    }

    @Test
    void registerDuplicatePhoneFromUniqueIndexIsRejected() {
        when(userRepository.existsByPhone("13800000005")).thenReturn(false);
        when(passwordEncoder.encode(anyString())).thenReturn("bcrypt-hash");
        when(userRepository.saveAndFlush(any(User.class)))
                .thenThrow(new DataIntegrityViolationException("duplicate phone"));

        ApiException exception = assertThrows(ApiException.class, () -> authService.register(
                new RegisterRequest("13800000005", "123456", "新用户", Role.SENDER, SenderType.INDIVIDUAL)));

        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.PHONE_ALREADY_REGISTERED);
    }

    @Test
    void loginReturnsTokenAndUser() {
        User user = user(1L, UserStatus.ACTIVE);
        when(userRepository.findByPhone("13800000001")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("123456", "hash")).thenReturn(true);
        when(jwtService.generateToken(1L)).thenReturn("jwt-token");

        AuthData result = authService.login(new LoginRequest("13800000001", "123456"));

        assertThat(result.token()).isEqualTo("jwt-token");
        assertThat(result.user().id()).isEqualTo(1L);
        assertThat(result.user().createdAt()).isEqualTo("2026-01-01 12:00:00");
    }

    @Test
    void loginWithUnknownPhoneIsRejected() {
        when(userRepository.findByPhone("13800000001")).thenReturn(Optional.empty());

        ApiException exception = assertThrows(ApiException.class,
                () -> authService.login(new LoginRequest("13800000001", "123456")));

        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.INVALID_CREDENTIALS);
    }

    @Test
    void loginWithWrongPasswordIsRejected() {
        User user = user(1L, UserStatus.ACTIVE);
        when(userRepository.findByPhone("13800000001")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong-password", "hash")).thenReturn(false);

        ApiException exception = assertThrows(ApiException.class,
                () -> authService.login(new LoginRequest("13800000001", "wrong-password")));

        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.INVALID_CREDENTIALS);
    }

    @Test
    void loginDisabledAccountWithCorrectPasswordIsRejected() {
        User user = user(1L, UserStatus.DISABLED);
        when(userRepository.findByPhone("13800000001")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("123456", "hash")).thenReturn(true);

        ApiException exception = assertThrows(ApiException.class,
                () -> authService.login(new LoginRequest("13800000001", "123456")));

        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.ACCOUNT_DISABLED);
    }

    @Test
    void loginDisabledAccountWithWrongPasswordIsInvalidCredentials() {
        User user = user(1L, UserStatus.DISABLED);
        when(userRepository.findByPhone("13800000001")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong-password", "hash")).thenReturn(false);

        ApiException exception = assertThrows(ApiException.class,
                () -> authService.login(new LoginRequest("13800000001", "wrong-password")));

        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.INVALID_CREDENTIALS);
    }

    @Test
    void meReturnsCurrentUser() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(user(1L, UserStatus.ACTIVE)));

        UserDto result = authService.me(1L);

        assertThat(result.id()).isEqualTo(1L);
        assertThat(result.phone()).isEqualTo("13800000001");
        assertThat(result.nickname()).isEqualTo("张三");
        assertThat(result.role()).isEqualTo(Role.SENDER);
        assertThat(result.createdAt()).isEqualTo("2026-01-01 12:00:00");
    }

    @Test
    void meWithUnknownUserIsRejected() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        ApiException exception = assertThrows(ApiException.class, () -> authService.me(99L));

        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.USER_NOT_FOUND);
    }

    private User user(long id, UserStatus status) {
        User user = new User(
                "13800000001",
                "hash",
                "张三",
                Role.SENDER,
                SenderType.INDIVIDUAL,
                null,
                status,
                LocalDateTime.of(2026, 1, 1, 12, 0, 0),
                LocalDateTime.of(2026, 1, 1, 12, 0, 0));
        ReflectionTestUtils.setField(user, "id", id);
        return user;
    }
}
