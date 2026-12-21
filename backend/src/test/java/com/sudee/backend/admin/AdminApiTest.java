package com.sudee.backend.admin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.sudee.backend.common.TimeFormat;
import com.sudee.backend.district.District;
import com.sudee.backend.district.DistrictRepository;
import com.sudee.backend.order.CancelOrderRequest;
import com.sudee.backend.order.CreateOrderRequest;
import com.sudee.backend.order.ItemCategory;
import com.sudee.backend.order.OrderRepository;
import com.sudee.backend.order.OrderService;
import com.sudee.backend.rider.RiderService;
import com.sudee.backend.security.AuthUser;
import com.sudee.backend.security.JwtService;
import com.sudee.backend.user.RiderStatus;
import com.sudee.backend.user.Role;
import com.sudee.backend.user.SenderType;
import com.sudee.backend.user.User;
import com.sudee.backend.user.UserRepository;
import com.sudee.backend.user.UserStatus;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:sudee-order-test;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "sudee.jwt.secret=order-test-secret-key-at-least-32-bytes-long-2026"
})
@AutoConfigureMockMvc
class AdminApiTest {

    private static final Set<String> USER_KEYS = Set.of(
            "id", "phone", "nickname", "role", "senderType", "riderStatus", "status", "createdAt");

    private static final Set<String> STATS_KEYS = Set.of(
            "senderCount", "riderApprovedCount", "riderPendingCount", "orderTotalCount",
            "orderStatusCounts", "completionRate", "totalTransactionAmount");

    private static final List<String> ORDER_STATUSES = List.of(
            "PENDING_PAYMENT", "WAITING_RIDER", "ACCEPTED", "PICKED_UP",
            "DELIVERED", "COMPLETED", "CANCELLED");

    private static final String PASSWORD_HASH = "$2a$10$ciw1G6RmHPToeiI6FqjAgukh/T981nck8AKapGYYMN8qTHZ0lfoxe";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private DistrictRepository districtRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private OrderService orderService;

    @Autowired
    private RiderService riderService;

    private District center;
    private District east;
    private User admin;
    private User sender;
    private User sender2;
    private User approvedRider;
    private User pendingRider;
    private User pendingRider2;
    private User rejectedRider;
    private User disabledSender;
    private String adminToken;
    private String senderToken;
    private String sender2Token;
    private String approvedRiderToken;
    private String pendingRiderToken;
    private String pendingRider2Token;
    private String rejectedRiderToken;

    @BeforeEach
    void setUp() {
        orderRepository.deleteAll();
        userRepository.deleteAll();
        districtRepository.deleteAll();

        center = districtRepository.save(new District("中心区", new BigDecimal("30.260000"), new BigDecimal("120.160000")));
        east = districtRepository.save(new District("东城区", new BigDecimal("30.260000"), new BigDecimal("120.210000")));

        admin = saveUser("13800000000", "平台管理员", Role.ADMIN, null, null, UserStatus.ACTIVE, "10:00");
        sender = saveUser("13800000001", "张三", Role.SENDER, SenderType.INDIVIDUAL, null, UserStatus.ACTIVE, "11:00");
        sender2 = saveUser("13800000002", "李四便利店", Role.SENDER, SenderType.MERCHANT, null, UserStatus.ACTIVE, "12:00");
        approvedRider = saveUser("13800000003", "骑手小王", Role.RIDER, null, RiderStatus.APPROVED, UserStatus.ACTIVE, "13:00");
        pendingRider = saveUser("13800000004", "骑手待审核", Role.RIDER, null, RiderStatus.PENDING, UserStatus.ACTIVE, "14:00");
        rejectedRider = saveUser("13800000005", "骑手被拒绝", Role.RIDER, null, RiderStatus.REJECTED, UserStatus.ACTIVE, "15:00");
        disabledSender = saveUser("13800000006", "禁用寄件人", Role.SENDER, SenderType.INDIVIDUAL, null, UserStatus.DISABLED, "16:00");
        pendingRider2 = saveUser("13800000007", "骑手待审核二", Role.RIDER, null, RiderStatus.PENDING, UserStatus.ACTIVE, "17:00");

        adminToken = jwtService.generateToken(admin.getId());
        senderToken = jwtService.generateToken(sender.getId());
        sender2Token = jwtService.generateToken(sender2.getId());
        approvedRiderToken = jwtService.generateToken(approvedRider.getId());
        pendingRiderToken = jwtService.generateToken(pendingRider.getId());
        pendingRider2Token = jwtService.generateToken(pendingRider2.getId());
        rejectedRiderToken = jwtService.generateToken(rejectedRider.getId());
    }

    @Test
    void adminEndpointsRequireAdminRole() throws Exception {
        expectError(get("/api/v1/admin/users").header(HttpHeaders.AUTHORIZATION, bearer(senderToken)),
                403, "FORBIDDEN");
        expectError(get("/api/v1/admin/orders").header(HttpHeaders.AUTHORIZATION, bearer(senderToken)),
                403, "FORBIDDEN");
        expectError(get("/api/v1/admin/stats").header(HttpHeaders.AUTHORIZATION, bearer(approvedRiderToken)),
                403, "FORBIDDEN");
        expectError(patch("/api/v1/admin/users/{id}/status", sender.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(senderToken))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"DISABLED\"}"),
                403, "FORBIDDEN");
        expectError(patch("/api/v1/admin/riders/{id}/review", pendingRider.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(senderToken))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"decision\":\"APPROVED\"}"),
                403, "FORBIDDEN");
        expectError(post("/api/v1/admin/orders/1/cancel")
                        .header(HttpHeaders.AUTHORIZATION, bearer(senderToken))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"平台取消\"}"),
                403, "FORBIDDEN");
        expectError(get("/api/v1/admin/users"), 401, "UNAUTHORIZED");
        expectError(get("/api/v1/admin/stats"), 401, "UNAUTHORIZED");

        mockMvc.perform(get("/api/v1/admin/stats").header(HttpHeaders.AUTHORIZATION, bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("OK"));
    }

    @Test
    void listUsersSupportsFiltersKeywordAndPagination() throws Exception {
        MvcResult allResult = mockMvc.perform(get("/api/v1/admin/users")
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("OK"))
                .andExpect(jsonPath("$.data.total").value(8))
                .andExpect(jsonPath("$.data.page").value(1))
                .andExpect(jsonPath("$.data.size").value(10))
                .andReturn();
        Map<String, Object> allData = JsonPath.read(allResult.getResponse().getContentAsString(), "$.data");
        List<Map<String, Object>> items = JsonPath.read(allResult.getResponse().getContentAsString(), "$.data.items");
        assertThat(items).hasSize(8);
        assertThat(items.get(0).keySet()).isEqualTo(USER_KEYS);
        assertThat(items.get(0).get("phone")).isEqualTo("13800000007");
        assertThat(items.get(7).get("phone")).isEqualTo("13800000000");
        assertThat(allData.get("items")).isInstanceOf(List.class);

        assertThat(phones("/api/v1/admin/users")).containsExactly(
                "13800000007", "13800000006", "13800000005", "13800000004",
                "13800000003", "13800000002", "13800000001", "13800000000");
        assertThat(phones("/api/v1/admin/users?role=SENDER")).containsExactly(
                "13800000006", "13800000002", "13800000001");
        assertThat(phones("/api/v1/admin/users?status=DISABLED")).containsExactly("13800000006");
        assertThat(phones("/api/v1/admin/users?riderStatus=PENDING")).containsExactly(
                "13800000007", "13800000004");
        assertThat(phones("/api/v1/admin/users?role=SENDER&status=ACTIVE")).containsExactly(
                "13800000002", "13800000001");
        assertThat(phones("/api/v1/admin/users?keyword=张三")).containsExactly("13800000001");
        assertThat(phones("/api/v1/admin/users?keyword=13800000004")).containsExactly("13800000004");
        assertThat(phones("/api/v1/admin/users?keyword=便利店")).containsExactly("13800000002");

        MvcResult pageResult = mockMvc.perform(get("/api/v1/admin/users")
                        .param("page", "1").param("size", "2")
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(8))
                .andExpect(jsonPath("$.data.page").value(1))
                .andExpect(jsonPath("$.data.size").value(2))
                .andReturn();
        List<String> pagePhones = JsonPath.read(pageResult.getResponse().getContentAsString(), "$.data.items[*].phone");
        assertThat(pagePhones).containsExactly("13800000007", "13800000006");
        assertThat(phones("/api/v1/admin/users?page=4&size=2")).containsExactly(
                "13800000001", "13800000000");

        expectError(get("/api/v1/admin/users?page=0").header(HttpHeaders.AUTHORIZATION, bearer(adminToken)),
                400, "VALIDATION_ERROR");
        expectError(get("/api/v1/admin/users?size=51").header(HttpHeaders.AUTHORIZATION, bearer(adminToken)),
                400, "VALIDATION_ERROR");
        expectError(get("/api/v1/admin/users?role=UNKNOWN").header(HttpHeaders.AUTHORIZATION, bearer(adminToken)),
                400, "VALIDATION_ERROR");
        expectError(get("/api/v1/admin/users?status=UNKNOWN").header(HttpHeaders.AUTHORIZATION, bearer(adminToken)),
                400, "VALIDATION_ERROR");
        expectError(get("/api/v1/admin/users?riderStatus=UNKNOWN").header(HttpHeaders.AUTHORIZATION, bearer(adminToken)),
                400, "VALIDATION_ERROR");
        expectError(get("/api/v1/admin/users").param("keyword", "a".repeat(51))
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken)),
                400, "VALIDATION_ERROR");
    }

    @Test
    void updateUserStatusDisablesAndEnablesWithoutCancellingOrders() throws Exception {
        long orderId = createOrder(sender, center.getId(), center.getId(), "1.2");

        MvcResult disabled = mockMvc.perform(patch("/api/v1/admin/users/{id}/status", sender.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"DISABLED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("OK"))
                .andExpect(jsonPath("$.data.id").value(sender.getId().intValue()))
                .andExpect(jsonPath("$.data.status").value("DISABLED"))
                .andReturn();
        assertThat(JsonPath.<Map<String, Object>>read(
                disabled.getResponse().getContentAsString(), "$.data").keySet()).isEqualTo(USER_KEYS);
        assertThat(orderRepository.findById(orderId).orElseThrow().getStatus().name())
                .isEqualTo("PENDING_PAYMENT");
        expectError(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phone\":\"13800000001\",\"password\":\"123456\"}"),
                403, "ACCOUNT_DISABLED");
        expectError(get("/api/v1/auth/me").header(HttpHeaders.AUTHORIZATION, bearer(senderToken)),
                403, "ACCOUNT_DISABLED");

        mockMvc.perform(patch("/api/v1/admin/users/{id}/status", sender.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"ACTIVE\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("ACTIVE"));
        mockMvc.perform(get("/api/v1/auth/me").header(HttpHeaders.AUTHORIZATION, bearer(senderToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("ACTIVE"));

        expectError(patch("/api/v1/admin/users/{id}/status", admin.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"DISABLED\"}"),
                409, "CANNOT_DISABLE_ADMIN");
        mockMvc.perform(patch("/api/v1/admin/users/{id}/status", admin.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"ACTIVE\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("ACTIVE"));
        expectError(patch("/api/v1/admin/users/{id}/status", 999999)
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"DISABLED\"}"),
                404, "USER_NOT_FOUND");
        expectError(patch("/api/v1/admin/users/{id}/status", sender.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"LOCKED\"}"),
                400, "VALIDATION_ERROR");
        expectError(patch("/api/v1/admin/users/{id}/status", sender.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"),
                400, "VALIDATION_ERROR");
    }

    @Test
    void reviewRiderOnlyAllowsPendingRiders() throws Exception {
        expectError(get("/api/v1/riders/hall").header(HttpHeaders.AUTHORIZATION, bearer(pendingRiderToken)),
                403, "RIDER_NOT_APPROVED");

        MvcResult approved = mockMvc.perform(patch("/api/v1/admin/riders/{id}/review", pendingRider.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"APPROVED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(pendingRider.getId().intValue()))
                .andExpect(jsonPath("$.data.riderStatus").value("APPROVED"))
                .andReturn();
        assertThat(JsonPath.<Map<String, Object>>read(
                approved.getResponse().getContentAsString(), "$.data").keySet()).isEqualTo(USER_KEYS);
        mockMvc.perform(get("/api/v1/riders/hall").header(HttpHeaders.AUTHORIZATION, bearer(pendingRiderToken)))
                .andExpect(status().isOk());

        expectError(patch("/api/v1/admin/riders/{id}/review", pendingRider.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"REJECTED\"}"),
                409, "RIDER_NOT_PENDING");
        mockMvc.perform(patch("/api/v1/admin/riders/{id}/review", pendingRider2.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"REJECTED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.riderStatus").value("REJECTED"));
        mockMvc.perform(get("/api/v1/riders/hall").header(HttpHeaders.AUTHORIZATION, bearer(pendingRider2Token)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("RIDER_NOT_APPROVED"));
        expectError(patch("/api/v1/admin/riders/{id}/review", approvedRider.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"APPROVED\"}"),
                409, "RIDER_NOT_PENDING");
        expectError(patch("/api/v1/admin/riders/{id}/review", sender.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"APPROVED\"}"),
                409, "RIDER_NOT_PENDING");
        expectError(patch("/api/v1/admin/riders/{id}/review", 999999)
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"APPROVED\"}"),
                404, "USER_NOT_FOUND");
        expectError(patch("/api/v1/admin/riders/{id}/review", pendingRider2.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"PENDING\"}"),
                400, "VALIDATION_ERROR");
        expectError(patch("/api/v1/admin/riders/{id}/review", pendingRider2.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"MAYBE\"}"),
                400, "VALIDATION_ERROR");
        expectError(patch("/api/v1/admin/riders/{id}/review", pendingRider2.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"),
                400, "VALIDATION_ERROR");
    }

    @Test
    void adminCanCancelUnfinishedOrdersWithOptionalRefund() throws Exception {
        long unpaidId = createOrder(sender, center.getId(), center.getId(), "1.2");
        mockMvc.perform(post("/api/v1/admin/orders/{id}/cancel", unpaidId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"平台取消\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CANCELLED"))
                .andExpect(jsonPath("$.data.paymentStatus").value("UNPAID"))
                .andExpect(jsonPath("$.data.cancelledBy").value(admin.getId().intValue()))
                .andExpect(jsonPath("$.data.cancelReason").value("平台取消"))
                .andExpect(jsonPath("$.data.cancelledAt").value(matchesPattern("\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2}")))
                .andExpect(jsonPath("$.data.refundedAt").value(nullValue()));
        expectError(post("/api/v1/admin/orders/{id}/cancel", unpaidId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"重复取消\"}"),
                409, "ORDER_STATE_CONFLICT");

        long paidWaitingId = paidOrder(sender, "6.5");
        mockMvc.perform(post("/api/v1/admin/orders/{id}/cancel", paidWaitingId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"骑手长时间未取件，平台取消\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CANCELLED"))
                .andExpect(jsonPath("$.data.paymentStatus").value("REFUNDED"))
                .andExpect(jsonPath("$.data.refundedAt").value(matchesPattern("\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2}")))
                .andExpect(jsonPath("$.data.paidAt").value(matchesPattern("\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2}")))
                .andExpect(jsonPath("$.data.cancelledBy").value(admin.getId().intValue()))
                .andExpect(jsonPath("$.data.cancelReason").value("骑手长时间未取件，平台取消"));

        long acceptedId = paidOrder(sender2, "6.5");
        riderService.grab(AuthUser.from(approvedRider), acceptedId);
        mockMvc.perform(post("/api/v1/admin/orders/{id}/cancel", acceptedId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"订单异常\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CANCELLED"))
                .andExpect(jsonPath("$.data.paymentStatus").value("REFUNDED"))
                .andExpect(jsonPath("$.data.riderId").value(approvedRider.getId().intValue()))
                .andExpect(jsonPath("$.data.cancelReason").value("订单异常"));

        long deliveredId = paidOrder(sender, "6.5");
        riderService.grab(AuthUser.from(approvedRider), deliveredId);
        riderService.pickup(AuthUser.from(approvedRider), deliveredId);
        riderService.deliver(AuthUser.from(approvedRider), deliveredId);
        mockMvc.perform(post("/api/v1/admin/orders/{id}/cancel", deliveredId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"超时未签收\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CANCELLED"))
                .andExpect(jsonPath("$.data.paymentStatus").value("REFUNDED"))
                .andExpect(jsonPath("$.data.deliveredAt").value(matchesPattern("\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2}")));

        long completedId = completedOrder(sender);
        expectError(post("/api/v1/admin/orders/{id}/cancel", completedId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"已完成不能取消\"}"),
                409, "ORDER_STATE_CONFLICT");
        expectError(post("/api/v1/admin/orders/999999/cancel")
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"不存在\"}"),
                404, "ORDER_NOT_FOUND");
        long pendingId = createOrder(sender, center.getId(), center.getId(), "1.2");
        expectError(post("/api/v1/admin/orders/{id}/cancel", pendingId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"\"}"),
                400, "VALIDATION_ERROR");
        expectError(post("/api/v1/admin/orders/{id}/cancel", pendingId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"" + "a".repeat(201) + "\"}"),
                400, "VALIDATION_ERROR");
        expectError(post("/api/v1/admin/orders/{id}/cancel", pendingId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"),
                400, "VALIDATION_ERROR");
    }

    @Test
    void adminListsAllOrdersWithStatusFilterAndPagination() throws Exception {
        long pending1 = createOrder(sender, center.getId(), center.getId(), "1.2");
        long waiting = paidOrder(sender, "6.5");
        long pending2 = createOrder(sender2, center.getId(), center.getId(), "1.2");
        long completed = completedOrder(sender2);
        long cancelled = createOrder(sender, center.getId(), center.getId(), "1.2");
        orderService.cancel(AuthUser.from(sender), cancelled, new CancelOrderRequest("不需要了"));

        MvcResult allResult = mockMvc.perform(get("/api/v1/admin/orders")
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(5))
                .andExpect(jsonPath("$.data.page").value(1))
                .andExpect(jsonPath("$.data.size").value(10))
                .andReturn();
        List<Map<String, Object>> items = JsonPath.read(allResult.getResponse().getContentAsString(), "$.data.items");
        assertThat(items).hasSize(5);
        assertThat(((Number) items.get(0).get("id")).longValue()).isEqualTo(cancelled);
        assertThat(items.get(0).get("senderId")).isNotNull();
        assertThat(items.get(0).keySet()).contains("senderNickname", "riderNickname", "pickupAddress",
                "deliveryAddress", "distanceKm", "totalAmount", "createdAt", "updatedAt");

        assertThat(orderIds("/api/v1/admin/orders?status=PENDING_PAYMENT")).containsExactlyInAnyOrder(
                pending1, pending2);
        assertThat(orderIds("/api/v1/admin/orders?status=WAITING_RIDER")).containsExactly(waiting);
        assertThat(orderIds("/api/v1/admin/orders?status=COMPLETED")).containsExactly(completed);
        assertThat(orderIds("/api/v1/admin/orders?status=CANCELLED")).containsExactly(cancelled);

        mockMvc.perform(get("/api/v1/admin/orders")
                        .param("page", "1").param("size", "2")
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(5))
                .andExpect(jsonPath("$.data.items.length()").value(2));
        mockMvc.perform(get("/api/v1/admin/orders")
                        .param("page", "3").param("size", "2")
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items.length()").value(1));
        expectError(get("/api/v1/admin/orders?page=0").header(HttpHeaders.AUTHORIZATION, bearer(adminToken)),
                400, "VALIDATION_ERROR");
        expectError(get("/api/v1/admin/orders?size=51").header(HttpHeaders.AUTHORIZATION, bearer(adminToken)),
                400, "VALIDATION_ERROR");
        expectError(get("/api/v1/admin/orders?status=BAD").header(HttpHeaders.AUTHORIZATION, bearer(adminToken)),
                400, "VALIDATION_ERROR");
    }

    @Test
    void statsFollowProductSpecDefinition() throws Exception {
        MvcResult emptyResult = mockMvc.perform(get("/api/v1/admin/stats")
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("OK"))
                .andReturn();
        Map<String, Object> empty = JsonPath.read(emptyResult.getResponse().getContentAsString(), "$.data");
        assertThat(empty.keySet()).isEqualTo(STATS_KEYS);
        assertThat(number(empty, "senderCount").longValue()).isEqualTo(3L);
        assertThat(number(empty, "riderApprovedCount").longValue()).isEqualTo(1L);
        assertThat(number(empty, "riderPendingCount").longValue()).isEqualTo(2L);
        assertThat(number(empty, "orderTotalCount").longValue()).isZero();
        assertThat(number(empty, "completionRate").doubleValue()).isZero();
        assertThat(number(empty, "totalTransactionAmount").longValue()).isZero();
        Map<String, Object> emptyCounts = JsonPath.read(emptyResult.getResponse().getContentAsString(),
                "$.data.orderStatusCounts");
        assertThat(emptyCounts.keySet()).containsExactlyInAnyOrderElementsOf(ORDER_STATUSES);
        assertThat(emptyCounts.values().stream().mapToLong(value -> ((Number) value).longValue()).sum()).isZero();

        createOrder(sender, center.getId(), center.getId(), "1.2");
        paidOrder(sender, "1.2");
        long accepted = paidOrder(sender, "6.5");
        riderService.grab(AuthUser.from(approvedRider), accepted);
        completedOrder(sender);
        long cancelledUnpaid = createOrder(sender, center.getId(), center.getId(), "1.2");
        orderService.cancel(AuthUser.from(sender), cancelledUnpaid, new CancelOrderRequest("不需要了"));
        long cancelledRefunded = paidOrder(sender, "6.5");
        orderService.cancel(AuthUser.from(sender), cancelledRefunded, new CancelOrderRequest("不需要了"));

        MvcResult statsResult = mockMvc.perform(get("/api/v1/admin/stats")
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken)))
                .andExpect(status().isOk())
                .andReturn();
        Map<String, Object> stats = JsonPath.read(statsResult.getResponse().getContentAsString(), "$.data");
        assertThat(stats.keySet()).isEqualTo(STATS_KEYS);
        assertThat(number(stats, "senderCount").longValue()).isEqualTo(3L);
        assertThat(number(stats, "riderApprovedCount").longValue()).isEqualTo(1L);
        assertThat(number(stats, "riderPendingCount").longValue()).isEqualTo(2L);
        assertThat(number(stats, "orderTotalCount").longValue()).isEqualTo(6L);
        assertThat(number(stats, "completionRate").doubleValue()).isEqualTo(0.1667);
        assertThat(number(stats, "totalTransactionAmount").longValue()).isEqualTo(4600L);
        Map<String, Object> counts = JsonPath.read(statsResult.getResponse().getContentAsString(),
                "$.data.orderStatusCounts");
        assertThat(counts).containsEntry("PENDING_PAYMENT", 1)
                .containsEntry("WAITING_RIDER", 1)
                .containsEntry("ACCEPTED", 1)
                .containsEntry("PICKED_UP", 0)
                .containsEntry("DELIVERED", 0)
                .containsEntry("COMPLETED", 1)
                .containsEntry("CANCELLED", 2);
    }

    private User saveUser(
            String phone,
            String nickname,
            Role role,
            SenderType senderType,
            RiderStatus riderStatus,
            UserStatus status,
            String time) {
        LocalDateTime dateTime = LocalDateTime.parse("2026-01-01 " + time + ":00", TimeFormat.FORMATTER);
        return userRepository.save(new User(
                phone, PASSWORD_HASH, nickname, role, senderType, riderStatus, status, dateTime, dateTime));
    }

    private long createOrder(User owner, long pickupId, long deliveryId, String weightKg) {
        CreateOrderRequest request = new CreateOrderRequest(
                pickupId,
                "中心区人民路 88 号",
                "张三",
                "13800000001",
                deliveryId,
                "东城区建设街 12 号",
                "李四",
                "13900000001",
                ItemCategory.DOCUMENT,
                "合同文件一份",
                new BigDecimal(weightKg),
                null,
                "请轻拿轻放");
        return orderService.create(AuthUser.from(owner), request).id();
    }

    private long paidOrder(User owner, String weightKg) {
        long id = createOrder(owner, center.getId(), east.getId(), weightKg);
        orderService.pay(AuthUser.from(owner), id);
        return id;
    }

    private long completedOrder(User owner) {
        long id = paidOrder(owner, "6.5");
        riderService.grab(AuthUser.from(approvedRider), id);
        riderService.pickup(AuthUser.from(approvedRider), id);
        riderService.deliver(AuthUser.from(approvedRider), id);
        orderService.confirm(AuthUser.from(owner), id);
        return id;
    }

    private List<String> phones(String url) throws Exception {
        MvcResult result = mockMvc.perform(get(url).header(HttpHeaders.AUTHORIZATION, bearer(adminToken)))
                .andExpect(status().isOk())
                .andReturn();
        return JsonPath.read(result.getResponse().getContentAsString(), "$.data.items[*].phone");
    }

    private List<Long> orderIds(String url) throws Exception {
        MvcResult result = mockMvc.perform(get(url).header(HttpHeaders.AUTHORIZATION, bearer(adminToken)))
                .andExpect(status().isOk())
                .andReturn();
        List<Number> ids = JsonPath.read(result.getResponse().getContentAsString(), "$.data.items[*].id");
        return ids.stream().map(Number::longValue).toList();
    }

    private Number number(Map<String, Object> map, String key) {
        return (Number) map.get(key);
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }

    private void expectError(MockHttpServletRequestBuilder request, int expectedStatus, String expectedCode)
            throws Exception {
        mockMvc.perform(request)
                .andExpect(status().is(expectedStatus))
                .andExpect(jsonPath("$.code").value(expectedCode))
                .andExpect(jsonPath("$.data").value(nullValue()));
    }
}
