package com.sudee.backend.auth;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sudee.backend.common.ApiException;
import com.sudee.backend.common.ErrorCode;
import com.sudee.backend.config.SecurityConfig;
import com.sudee.backend.district.DistrictController;
import com.sudee.backend.district.DistrictDto;
import com.sudee.backend.district.DistrictService;
import com.sudee.backend.security.JwtService;
import com.sudee.backend.security.RestAccessDeniedHandler;
import com.sudee.backend.security.RestAuthenticationEntryPoint;
import com.sudee.backend.security.SecurityErrorWriter;
import com.sudee.backend.user.RiderStatus;
import com.sudee.backend.user.Role;
import com.sudee.backend.user.SenderType;
import com.sudee.backend.user.User;
import com.sudee.backend.user.UserDto;
import com.sudee.backend.user.UserRepository;
import com.sudee.backend.user.UserStatus;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = {AuthController.class, DistrictController.class, AdminOnlyTestController.class})
@Import({
        SecurityConfig.class,
        JwtService.class,
        SecurityErrorWriter.class,
        RestAuthenticationEntryPoint.class,
        RestAccessDeniedHandler.class
})
class AuthApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private AuthService authService;

    @MockitoBean
    private DistrictService districtService;

    @MockitoBean
    private UserRepository userRepository;

    @Test
    void registerReturnsTokenAndUser() throws Exception {
        when(authService.register(any(RegisterRequest.class))).thenReturn(new AuthData(
                "jwt-token",
                new UserDto(6L, "13800000005", "新用户", Role.SENDER, SenderType.INDIVIDUAL,
                        null, UserStatus.ACTIVE, "2026-01-01 12:00:00")));

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"phone":"13800000005","password":"123456","nickname":"新用户",\
                                "role":"SENDER","senderType":"INDIVIDUAL"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("OK"))
                .andExpect(jsonPath("$.message").value("success"))
                .andExpect(jsonPath("$.data.token").value("jwt-token"))
                .andExpect(jsonPath("$.data.user.id").value(6))
                .andExpect(jsonPath("$.data.user.phone").value("13800000005"))
                .andExpect(jsonPath("$.data.user.nickname").value("新用户"))
                .andExpect(jsonPath("$.data.user.role").value("SENDER"))
                .andExpect(jsonPath("$.data.user.senderType").value("INDIVIDUAL"))
                .andExpect(jsonPath("$.data.user.riderStatus").value(nullValue()))
                .andExpect(jsonPath("$.data.user.status").value("ACTIVE"))
                .andExpect(jsonPath("$.data.user.createdAt").value("2026-01-01 12:00:00"));
    }

    @Test
    void registerWithInvalidPhoneReturnsValidationError() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"phone":"12345","password":"123456","nickname":"新用户",\
                                "role":"SENDER","senderType":"INDIVIDUAL"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.message").value(containsString("手机号格式不正确")))
                .andExpect(jsonPath("$.data").value(nullValue()));
        verify(authService, never()).register(any());
    }

    @Test
    void registerWithMalformedJsonReturnsValidationError() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.data").value(nullValue()));
    }

    @Test
    void registerBusinessValidationErrorIsMapped() throws Exception {
        when(authService.register(any(RegisterRequest.class))).thenThrow(
                new ApiException(ErrorCode.VALIDATION_ERROR, "参数校验失败：不能注册管理员账号"));

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"phone":"13800000007","password":"123456","nickname":"管理员",\
                                "role":"ADMIN"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.message").value("参数校验失败：不能注册管理员账号"))
                .andExpect(jsonPath("$.data").value(nullValue()));
    }

    @Test
    void registerDuplicatePhoneReturnsConflict() throws Exception {
        when(authService.register(any(RegisterRequest.class)))
                .thenThrow(new ApiException(ErrorCode.PHONE_ALREADY_REGISTERED));

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"phone":"13800000001","password":"123456","nickname":"重复",\
                                "role":"SENDER","senderType":"INDIVIDUAL"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PHONE_ALREADY_REGISTERED"))
                .andExpect(jsonPath("$.data").value(nullValue()));
    }

    @Test
    void loginReturnsTokenAndUser() throws Exception {
        when(authService.login(any(LoginRequest.class))).thenReturn(new AuthData(
                "login-token",
                new UserDto(1L, "13800000001", "张三", Role.SENDER, SenderType.INDIVIDUAL,
                        null, UserStatus.ACTIVE, "2026-01-01 12:00:00")));

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"phone":"13800000001","password":"123456"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("OK"))
                .andExpect(jsonPath("$.data.token").value("login-token"))
                .andExpect(jsonPath("$.data.user.id").value(1));
    }

    @Test
    void loginWithWrongCredentialsReturnsUnauthorized() throws Exception {
        when(authService.login(any(LoginRequest.class)))
                .thenThrow(new ApiException(ErrorCode.INVALID_CREDENTIALS));

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"phone":"13800000001","password":"wrong-password"}
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"))
                .andExpect(jsonPath("$.message").value("手机号或密码错误"))
                .andExpect(jsonPath("$.data").value(nullValue()));
    }

    @Test
    void loginWithDisabledAccountReturnsForbidden() throws Exception {
        when(authService.login(any(LoginRequest.class)))
                .thenThrow(new ApiException(ErrorCode.ACCOUNT_DISABLED));

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"phone":"13800000001","password":"123456"}
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCOUNT_DISABLED"))
                .andExpect(jsonPath("$.data").value(nullValue()));
    }

    @Test
    void meWithoutTokenReturnsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/v1/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"))
                .andExpect(jsonPath("$.message").value("请先登录"))
                .andExpect(jsonPath("$.data").value(nullValue()));
    }

    @Test
    void meWithValidTokenReturnsCurrentUser() throws Exception {
        User user = user(1L, Role.SENDER, SenderType.INDIVIDUAL, null, UserStatus.ACTIVE);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(authService.me(1L)).thenReturn(new UserDto(1L, "13800000001", "张三", Role.SENDER,
                SenderType.INDIVIDUAL, null, UserStatus.ACTIVE, "2026-01-01 12:00:00"));

        mockMvc.perform(get("/api/v1/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + jwtService.generateToken(1L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("OK"))
                .andExpect(jsonPath("$.data.id").value(1))
                .andExpect(jsonPath("$.data.phone").value("13800000001"))
                .andExpect(jsonPath("$.data.nickname").value("张三"))
                .andExpect(jsonPath("$.data.role").value("SENDER"))
                .andExpect(jsonPath("$.data.senderType").value("INDIVIDUAL"))
                .andExpect(jsonPath("$.data.riderStatus").value(nullValue()))
                .andExpect(jsonPath("$.data.status").value("ACTIVE"))
                .andExpect(jsonPath("$.data.createdAt").value("2026-01-01 12:00:00"));
    }

    @Test
    void meWithInvalidTokenReturnsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/v1/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer not-a-jwt"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"))
                .andExpect(jsonPath("$.data").value(nullValue()));
    }

    @Test
    void meWithDisabledAccountTokenReturnsForbidden() throws Exception {
        User user = user(2L, Role.SENDER, SenderType.INDIVIDUAL, null, UserStatus.DISABLED);
        when(userRepository.findById(2L)).thenReturn(Optional.of(user));

        mockMvc.perform(get("/api/v1/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + jwtService.generateToken(2L)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCOUNT_DISABLED"))
                .andExpect(jsonPath("$.message").value("账号已被禁用"))
                .andExpect(jsonPath("$.data").value(nullValue()));
    }

    @Test
    void registerWithoutJsonContentTypeReturnsValidationError() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                        .content("""
                                {"phone":"13800000005","password":"123456","nickname":"新用户",\
                                "role":"SENDER","senderType":"INDIVIDUAL"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.data").value(nullValue()));
        verify(authService, never()).register(any());
    }

    @Test
    void districtsArePublic() throws Exception {
        when(districtService.list()).thenReturn(List.of(
                new DistrictDto(1L, "中心区"),
                new DistrictDto(2L, "东城区")));

        mockMvc.perform(get("/api/v1/districts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("OK"))
                .andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.data[0].id").value(1))
                .andExpect(jsonPath("$.data[0].name").value("中心区"))
                .andExpect(jsonPath("$.data[1].id").value(2))
                .andExpect(jsonPath("$.data[1].name").value("东城区"));
    }

    @Test
    void nonAdminRoleIsForbiddenOnAdminEndpoint() throws Exception {
        User sender = user(1L, Role.SENDER, SenderType.INDIVIDUAL, null, UserStatus.ACTIVE);
        User admin = user(3L, Role.ADMIN, null, null, UserStatus.ACTIVE);
        when(userRepository.findById(1L)).thenReturn(Optional.of(sender));
        when(userRepository.findById(3L)).thenReturn(Optional.of(admin));

        mockMvc.perform(get("/api/v1/test/admin-only")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + jwtService.generateToken(1L)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"))
                .andExpect(jsonPath("$.data").value(nullValue()));

        mockMvc.perform(get("/api/v1/test/admin-only")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + jwtService.generateToken(3L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("OK"))
                .andExpect(jsonPath("$.data").value("allowed"));
    }

    private User user(long id, Role role, SenderType senderType, RiderStatus riderStatus, UserStatus status) {
        User user = new User(
                "13800000001",
                "hash",
                "张三",
                role,
                senderType,
                riderStatus,
                status,
                LocalDateTime.of(2026, 1, 1, 12, 0, 0),
                LocalDateTime.of(2026, 1, 1, 12, 0, 0));
        ReflectionTestUtils.setField(user, "id", id);
        return user;
    }

}
