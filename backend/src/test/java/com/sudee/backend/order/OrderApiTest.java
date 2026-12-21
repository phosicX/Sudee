package com.sudee.backend.order;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.sudee.backend.common.ApiException;
import com.sudee.backend.common.ErrorCode;
import com.sudee.backend.common.TimeFormat;
import com.sudee.backend.district.District;
import com.sudee.backend.district.DistrictRepository;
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
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:sudee-order-test;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "sudee.jwt.secret=order-test-secret-key-at-least-32-bytes-long-2026"
})
@AutoConfigureMockMvc
class OrderApiTest {

    private static final Set<String> ORDER_KEYS = Set.of(
            "id", "status", "paymentStatus", "senderId", "senderNickname", "senderPhone",
            "riderId", "riderNickname", "riderPhone", "pickupDistrict", "pickupAddress",
            "pickupContact", "pickupPhone", "deliveryDistrict", "deliveryAddress",
            "receiverName", "receiverPhone", "itemCategory", "itemDescription", "weightKg",
            "expectedPickupTime", "note", "distanceKm", "distanceFee", "weightFee", "totalAmount",
            "paidAt", "refundedAt", "acceptedAt", "pickedUpAt", "deliveredAt", "completedAt",
            "cancelledAt", "cancelledBy", "cancelReason", "createdAt", "updatedAt");

    private static final Set<String> HALL_KEYS = Set.of(
            "id", "status", "pickupDistrict", "deliveryDistrict", "distanceKm", "weightKg",
            "itemCategory", "itemDescription", "expectedPickupTime", "totalAmount", "createdAt");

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
    private RiderService riderService;

    private District center;
    private District east;
    private User sender;
    private User otherSender;
    private User rider;
    private User otherRider;
    private User pendingRider;
    private User rejectedRider;
    private User admin;
    private String senderToken;
    private String otherSenderToken;
    private String riderToken;
    private String otherRiderToken;
    private String pendingRiderToken;
    private String rejectedRiderToken;
    private String adminToken;

    @BeforeEach
    void setUp() {
        orderRepository.deleteAll();
        userRepository.deleteAll();
        districtRepository.deleteAll();

        center = districtRepository.save(new District("中心区", new BigDecimal("30.260000"), new BigDecimal("120.160000")));
        east = districtRepository.save(new District("东城区", new BigDecimal("30.260000"), new BigDecimal("120.210000")));

        sender = saveUser("13800000011", "寄件人", Role.SENDER, SenderType.INDIVIDUAL, null);
        otherSender = saveUser("13800000012", "其他寄件人", Role.SENDER, SenderType.MERCHANT, null);
        rider = saveUser("13800000013", "已通过骑手", Role.RIDER, null, RiderStatus.APPROVED);
        otherRider = saveUser("13800000014", "其他骑手", Role.RIDER, null, RiderStatus.APPROVED);
        pendingRider = saveUser("13800000015", "待审核骑手", Role.RIDER, null, RiderStatus.PENDING);
        rejectedRider = saveUser("13800000016", "被拒绝骑手", Role.RIDER, null, RiderStatus.REJECTED);
        admin = saveUser("13800000017", "管理员", Role.ADMIN, null, null);

        senderToken = jwtService.generateToken(sender.getId());
        otherSenderToken = jwtService.generateToken(otherSender.getId());
        riderToken = jwtService.generateToken(rider.getId());
        otherRiderToken = jwtService.generateToken(otherRider.getId());
        pendingRiderToken = jwtService.generateToken(pendingRider.getId());
        rejectedRiderToken = jwtService.generateToken(rejectedRider.getId());
        adminToken = jwtService.generateToken(admin.getId());
    }

    @Test
    void quoteReturnsContractPricing() throws Exception {
        mockMvc.perform(post("/api/v1/orders/quote")
                        .header(HttpHeaders.AUTHORIZATION, bearer(senderToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(quoteBody(6.5)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("OK"))
                .andExpect(jsonPath("$.data.distanceKm").value(7))
                .andExpect(jsonPath("$.data.distanceFee").value(1400))
                .andExpect(jsonPath("$.data.weightFee").value(200))
                .andExpect(jsonPath("$.data.totalAmount").value(1600));
    }

    @Test
    void quoteAndCreateRequireSenderRole() throws Exception {
        mockMvc.perform(post("/api/v1/orders/quote")
                        .header(HttpHeaders.AUTHORIZATION, bearer(riderToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(quoteBody(1.2)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));

        mockMvc.perform(post("/api/v1/orders/quote")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(quoteBody(1.2)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));

        mockMvc.perform(post("/api/v1/orders")
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody(1.2)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void quoteRejectsInvalidInput() throws Exception {
        postQuoteExpectError(senderToken, quoteBody(5.555), 400, "VALIDATION_ERROR");
        postQuoteExpectError(senderToken, quoteBody(50.01), 400, "VALIDATION_ERROR");
        String unknownDistrict = """
                {"pickupDistrictId":999999,"deliveryDistrictId":%d,"weightKg":1.2}
                """.formatted(east.getId());
        postQuoteExpectError(senderToken, unknownDistrict, 404, "DISTRICT_NOT_FOUND");
        String missingDistrict = """
                {"deliveryDistrictId":%d,"weightKg":1.2}
                """.formatted(east.getId());
        postQuoteExpectError(senderToken, missingDistrict, 400, "VALIDATION_ERROR");
    }

    @Test
    void createOrderStartsPendingPaymentAndReturnsFullOrder() throws Exception {
        String expectedPickupTime = TimeFormat.format(TimeFormat.now().plusDays(1));
        String payload = createBody(6.5, expectedPickupTime);

        MvcResult result = mockMvc.perform(post("/api/v1/orders")
                        .header(HttpHeaders.AUTHORIZATION, bearer(senderToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("OK"))
                .andExpect(jsonPath("$.data.status").value("PENDING_PAYMENT"))
                .andExpect(jsonPath("$.data.paymentStatus").value("UNPAID"))
                .andExpect(jsonPath("$.data.senderId").value(sender.getId().intValue()))
                .andExpect(jsonPath("$.data.senderNickname").value("寄件人"))
                .andExpect(jsonPath("$.data.senderPhone").value("13800000011"))
                .andExpect(jsonPath("$.data.riderId").value(nullValue()))
                .andExpect(jsonPath("$.data.riderNickname").value(nullValue()))
                .andExpect(jsonPath("$.data.riderPhone").value(nullValue()))
                .andExpect(jsonPath("$.data.pickupDistrict.id").value(center.getId().intValue()))
                .andExpect(jsonPath("$.data.pickupDistrict.name").value("中心区"))
                .andExpect(jsonPath("$.data.deliveryDistrict.id").value(east.getId().intValue()))
                .andExpect(jsonPath("$.data.deliveryDistrict.name").value("东城区"))
                .andExpect(jsonPath("$.data.itemCategory").value("DOCUMENT"))
                .andExpect(jsonPath("$.data.expectedPickupTime").value(expectedPickupTime))
                .andExpect(jsonPath("$.data.note").value("请轻拿轻放"))
                .andExpect(jsonPath("$.data.distanceKm").value(7))
                .andExpect(jsonPath("$.data.distanceFee").value(1400))
                .andExpect(jsonPath("$.data.weightFee").value(200))
                .andExpect(jsonPath("$.data.totalAmount").value(1600))
                .andExpect(jsonPath("$.data.paidAt").value(nullValue()))
                .andExpect(jsonPath("$.data.refundedAt").value(nullValue()))
                .andExpect(jsonPath("$.data.acceptedAt").value(nullValue()))
                .andExpect(jsonPath("$.data.pickedUpAt").value(nullValue()))
                .andExpect(jsonPath("$.data.deliveredAt").value(nullValue()))
                .andExpect(jsonPath("$.data.completedAt").value(nullValue()))
                .andExpect(jsonPath("$.data.cancelledAt").value(nullValue()))
                .andExpect(jsonPath("$.data.cancelledBy").value(nullValue()))
                .andExpect(jsonPath("$.data.cancelReason").value(nullValue()))
                .andExpect(jsonPath("$.data.createdAt").value(matchesPattern("\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2}")))
                .andReturn();

        Map<String, Object> data = JsonPath.read(result.getResponse().getContentAsString(), "$.data");
        assertThat(data.keySet()).isEqualTo(ORDER_KEYS);
        assertThat(((Number) data.get("weightKg")).doubleValue()).isEqualTo(6.5);
        assertThat(data.get("pickupAddress")).isEqualTo("中心区人民路 88 号");
        assertThat(data.get("deliveryAddress")).isEqualTo("东城区建设街 12 号");

        long id = ((Number) data.get("id")).longValue();
        mockMvc.perform(get("/api/v1/orders/{id}", id)
                        .header(HttpHeaders.AUTHORIZATION, bearer(senderToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value((int) id))
                .andExpect(jsonPath("$.data.status").value("PENDING_PAYMENT"));
    }

    @Test
    void createOrderRejectsInvalidInput() throws Exception {
        String pastTime = TimeFormat.format(TimeFormat.now().minusMinutes(1));
        postCreateExpectError(senderToken, createBody(1.2, pastTime), 400, "VALIDATION_ERROR");
        postCreateExpectError(senderToken, createBody(1.2, "2099/01/01 12:00"), 400, "VALIDATION_ERROR");
        postCreateExpectError(senderToken, createBody(1.2, "2099-01-01 12:00:00").replace("13800000001", "12345"),
                400, "VALIDATION_ERROR");
        postCreateExpectError(senderToken, createBody(1.2).replace("\"请轻拿轻放\"",
                "\"" + "a".repeat(201) + "\""), 400, "VALIDATION_ERROR");
        postCreateExpectError(senderToken, createBody(1.2).replace("DOCUMENT", "UNKNOWN"), 400, "VALIDATION_ERROR");
        String unknownDistrict = """
                {"pickupDistrictId":999999,"pickupAddress":"地址","pickupContact":"张三","pickupPhone":"13800000001",
                 "deliveryDistrictId":%d,"deliveryAddress":"地址","receiverName":"李四","receiverPhone":"13900000001",
                 "itemCategory":"DOCUMENT","itemDescription":"物品","weightKg":1.2}
                """.formatted(east.getId());
        postCreateExpectError(senderToken, unknownDistrict, 404, "DISTRICT_NOT_FOUND");
    }

    @Test
    void senderCanPayAndRepeatedPayIsIdempotent() throws Exception {
        long id = createOrder("6.5");

        MvcResult firstPay = pay(id);
        String firstPaidAt = JsonPath.read(firstPay.getResponse().getContentAsString(), "$.data.paidAt");
        mockMvc.perform(post("/api/v1/orders/{id}/pay", id)
                        .header(HttpHeaders.AUTHORIZATION, bearer(senderToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("WAITING_RIDER"))
                .andExpect(jsonPath("$.data.paymentStatus").value("PAID"))
                .andExpect(jsonPath("$.data.paidAt").value(firstPaidAt))
                .andExpect(jsonPath("$.data.acceptedAt").value(nullValue()));

        mockMvc.perform(get("/api/v1/orders/{id}", id)
                        .header(HttpHeaders.AUTHORIZATION, bearer(senderToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("WAITING_RIDER"))
                .andExpect(jsonPath("$.data.paymentStatus").value("PAID"));
    }

    @Test
    void senderCancelUnpaidOrderKeepsUnpaid() throws Exception {
        long id = createOrder("1.2");

        mockMvc.perform(post("/api/v1/orders/{id}/cancel", id)
                        .header(HttpHeaders.AUTHORIZATION, bearer(senderToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"不需要了\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CANCELLED"))
                .andExpect(jsonPath("$.data.paymentStatus").value("UNPAID"))
                .andExpect(jsonPath("$.data.cancelReason").value("不需要了"))
                .andExpect(jsonPath("$.data.cancelledBy").value(sender.getId().intValue()))
                .andExpect(jsonPath("$.data.cancelledAt").value(matchesPattern("\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2}")))
                .andExpect(jsonPath("$.data.refundedAt").value(nullValue()));

        errorOf(post("/api/v1/orders/{id}/pay", id).header(HttpHeaders.AUTHORIZATION, bearer(senderToken)),
                409, "ORDER_STATE_CONFLICT");
        errorOf(post("/api/v1/orders/{id}/cancel", id).header(HttpHeaders.AUTHORIZATION, bearer(senderToken)),
                409, "ORDER_STATE_CONFLICT");
    }

    @Test
    void senderCancelPaidWaitingOrderRefunds() throws Exception {
        long id = createOrder("6.5");
        pay(id);

        mockMvc.perform(post("/api/v1/orders/{id}/cancel", id)
                        .header(HttpHeaders.AUTHORIZATION, bearer(senderToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CANCELLED"))
                .andExpect(jsonPath("$.data.paymentStatus").value("REFUNDED"))
                .andExpect(jsonPath("$.data.refundedAt").value(matchesPattern("\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2}")))
                .andExpect(jsonPath("$.data.cancelledBy").value(sender.getId().intValue()))
                .andExpect(jsonPath("$.data.paidAt").value(matchesPattern("\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2}")));
    }

    @Test
    void senderCannotCancelOrConfirmInIllegalState() throws Exception {
        long id = createOrder("1.2");
        errorOf(post("/api/v1/orders/{id}/confirm", id).header(HttpHeaders.AUTHORIZATION, bearer(senderToken)),
                409, "ORDER_STATE_CONFLICT");

        pay(id);
        mockMvc.perform(post("/api/v1/orders/{id}/grab", id)
                        .header(HttpHeaders.AUTHORIZATION, bearer(riderToken)))
                .andExpect(status().isOk());
        errorOf(post("/api/v1/orders/{id}/cancel", id).header(HttpHeaders.AUTHORIZATION, bearer(senderToken)),
                409, "ORDER_STATE_CONFLICT");
        errorOf(post("/api/v1/orders/{id}/pickup", id).header(HttpHeaders.AUTHORIZATION, bearer(otherRiderToken)),
                403, "FORBIDDEN");
        errorOf(post("/api/v1/orders/{id}/deliver", id).header(HttpHeaders.AUTHORIZATION, bearer(riderToken)),
                409, "ORDER_STATE_CONFLICT");
    }

    @Test
    void fullOrderLifecycleCompletesAndCountsEarnings() throws Exception {
        long id = createOrder("6.5");
        pay(id);
        mockMvc.perform(post("/api/v1/orders/{id}/grab", id)
                        .header(HttpHeaders.AUTHORIZATION, bearer(riderToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("ACCEPTED"))
                .andExpect(jsonPath("$.data.riderId").value(rider.getId().intValue()))
                .andExpect(jsonPath("$.data.riderNickname").value("已通过骑手"));
        mockMvc.perform(post("/api/v1/orders/{id}/pickup", id)
                        .header(HttpHeaders.AUTHORIZATION, bearer(riderToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("PICKED_UP"))
                .andExpect(jsonPath("$.data.pickedUpAt").value(matchesPattern("\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2}")));
        mockMvc.perform(post("/api/v1/orders/{id}/deliver", id)
                        .header(HttpHeaders.AUTHORIZATION, bearer(riderToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("DELIVERED"))
                .andExpect(jsonPath("$.data.deliveredAt").value(matchesPattern("\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2}")));
        errorOf(post("/api/v1/orders/{id}/confirm", id).header(HttpHeaders.AUTHORIZATION, bearer(riderToken)),
                403, "FORBIDDEN");
        errorOf(post("/api/v1/orders/{id}/confirm", id).header(HttpHeaders.AUTHORIZATION, bearer(otherSenderToken)),
                403, "FORBIDDEN");
        mockMvc.perform(post("/api/v1/orders/{id}/confirm", id)
                        .header(HttpHeaders.AUTHORIZATION, bearer(senderToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("COMPLETED"))
                .andExpect(jsonPath("$.data.completedAt").value(matchesPattern("\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2}")));

        mockMvc.perform(get("/api/v1/riders/me/earnings")
                        .header(HttpHeaders.AUTHORIZATION, bearer(riderToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.completedOrderCount").value(1))
                .andExpect(jsonPath("$.data.totalEarnings").value(1600));

        mockMvc.perform(get("/api/v1/orders")
                        .header(HttpHeaders.AUTHORIZATION, bearer(otherSenderToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(0));
        mockMvc.perform(get("/api/v1/orders/{id}", id)
                        .header(HttpHeaders.AUTHORIZATION, bearer(otherSenderToken)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
        mockMvc.perform(get("/api/v1/orders/{id}", id)
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value((int) id));
        mockMvc.perform(get("/api/v1/orders/{id}", id)
                        .header(HttpHeaders.AUTHORIZATION, bearer(riderToken)))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/orders/{id}", id)
                        .header(HttpHeaders.AUTHORIZATION, bearer(otherRiderToken)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void pendingAndRejectedRidersCannotUseHallOrGrab() throws Exception {
        long id = createOrder("1.2");
        pay(id);

        mockMvc.perform(get("/api/v1/riders/hall")
                        .header(HttpHeaders.AUTHORIZATION, bearer(pendingRiderToken)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("RIDER_NOT_APPROVED"));
        mockMvc.perform(post("/api/v1/orders/{id}/grab", id)
                        .header(HttpHeaders.AUTHORIZATION, bearer(rejectedRiderToken)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("RIDER_NOT_APPROVED"));
        mockMvc.perform(get("/api/v1/riders/hall")
                        .header(HttpHeaders.AUTHORIZATION, bearer(rejectedRiderToken)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("RIDER_NOT_APPROVED"));
        mockMvc.perform(post("/api/v1/orders/{id}/grab", id)
                        .header(HttpHeaders.AUTHORIZATION, bearer(pendingRiderToken)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("RIDER_NOT_APPROVED"));
        mockMvc.perform(get("/api/v1/riders/me/earnings")
                        .header(HttpHeaders.AUTHORIZATION, bearer(pendingRiderToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.completedOrderCount").value(0))
                .andExpect(jsonPath("$.data.totalEarnings").value(0));
        mockMvc.perform(get("/api/v1/riders/hall")
                        .header(HttpHeaders.AUTHORIZATION, bearer(senderToken)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void secondRiderGrabReturnsAlreadyTaken() throws Exception {
        long id = createOrder("1.2");
        pay(id);
        mockMvc.perform(post("/api/v1/orders/{id}/grab", id)
                        .header(HttpHeaders.AUTHORIZATION, bearer(riderToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("ACCEPTED"));

        errorOf(post("/api/v1/orders/{id}/grab", id).header(HttpHeaders.AUTHORIZATION, bearer(otherRiderToken)),
                409, "ORDER_ALREADY_TAKEN");
        errorOf(post("/api/v1/orders/{id}/grab", id).header(HttpHeaders.AUTHORIZATION, bearer(riderToken)),
                409, "ORDER_ALREADY_TAKEN");

        long cancelledId = createOrder("1.2");
        mockMvc.perform(post("/api/v1/orders/{id}/cancel", cancelledId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(senderToken)))
                .andExpect(status().isOk());
        errorOf(post("/api/v1/orders/{id}/grab", cancelledId).header(HttpHeaders.AUTHORIZATION, bearer(riderToken)),
                409, "ORDER_ALREADY_TAKEN");
    }

    @Test
    void hallReturnsOnlyWaitingOrdersAsSummaryInCreatedOrder() throws Exception {
        long first = createOrder("1.2");
        long second = createOrder("6.5");
        pay(first);
        pay(second);

        MvcResult result = mockMvc.perform(get("/api/v1/riders/hall")
                        .header(HttpHeaders.AUTHORIZATION, bearer(riderToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("OK"))
                .andExpect(jsonPath("$.data.total").value(2))
                .andExpect(jsonPath("$.data.page").value(1))
                .andExpect(jsonPath("$.data.size").value(10))
                .andReturn();

        List<Map<String, Object>> items = JsonPath.read(result.getResponse().getContentAsString(), "$.data.items");
        assertThat(items).hasSize(2);
        assertThat(items.get(0).keySet()).isEqualTo(HALL_KEYS);
        assertThat(((Number) items.get(0).get("id")).longValue()).isEqualTo(first);
        assertThat(((Number) items.get(1).get("id")).longValue()).isEqualTo(second);
        assertThat(items.get(0).get("status")).isEqualTo("WAITING_RIDER");
        assertThat(items.get(0)).doesNotContainKeys(
                "pickupAddress", "pickupContact", "pickupPhone", "deliveryAddress",
                "receiverName", "receiverPhone", "note");
    }

    @Test
    void listOrdersFiltersPagesAndRejectsInvalidParameters() throws Exception {
        long first = createOrder("1.2");
        long second = createOrder("6.5");
        long third = createOrder("1.2");
        pay(third);

        MvcResult all = mockMvc.perform(get("/api/v1/orders")
                        .header(HttpHeaders.AUTHORIZATION, bearer(senderToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(3))
                .andExpect(jsonPath("$.data.page").value(1))
                .andExpect(jsonPath("$.data.size").value(10))
                .andReturn();
        List<Number> ids = JsonPath.read(all.getResponse().getContentAsString(), "$.data.items[*].id");
        assertThat(ids.stream().map(Number::longValue).toList()).containsExactly(third, second, first);

        MvcResult filtered = mockMvc.perform(get("/api/v1/orders")
                        .param("status", "WAITING_RIDER")
                        .header(HttpHeaders.AUTHORIZATION, bearer(senderToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1))
                .andReturn();
        List<Number> filteredIds = JsonPath.read(filtered.getResponse().getContentAsString(), "$.data.items[*].id");
        assertThat(filteredIds.stream().map(Number::longValue).toList()).containsExactly(third);

        mockMvc.perform(get("/api/v1/orders")
                        .param("page", "2")
                        .param("size", "1")
                        .header(HttpHeaders.AUTHORIZATION, bearer(senderToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items.length()").value(1))
                .andExpect(jsonPath("$.data.total").value(3))
                .andExpect(jsonPath("$.data.page").value(2))
                .andExpect(jsonPath("$.data.size").value(1));

        mockMvc.perform(get("/api/v1/orders")
                        .param("page", "0")
                        .header(HttpHeaders.AUTHORIZATION, bearer(senderToken)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        mockMvc.perform(get("/api/v1/orders")
                        .param("size", "51")
                        .header(HttpHeaders.AUTHORIZATION, bearer(senderToken)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        mockMvc.perform(get("/api/v1/orders")
                        .param("status", "NOT_A_STATUS")
                        .header(HttpHeaders.AUTHORIZATION, bearer(senderToken)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));

        mockMvc.perform(get("/api/v1/orders")
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));

        mockMvc.perform(post("/api/v1/orders/{id}/grab", third)
                        .header(HttpHeaders.AUTHORIZATION, bearer(riderToken)))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/orders")
                        .header(HttpHeaders.AUTHORIZATION, bearer(riderToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.items[0].id").value((int) third));
    }

    @Test
    void unauthenticatedAndUnknownOrderResponses() throws Exception {
        mockMvc.perform(get("/api/v1/orders"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
        mockMvc.perform(get("/api/v1/riders/hall"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));

        mockMvc.perform(get("/api/v1/orders/999999")
                        .header(HttpHeaders.AUTHORIZATION, bearer(senderToken)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ORDER_NOT_FOUND"));
        errorOf(post("/api/v1/orders/999999/pay").header(HttpHeaders.AUTHORIZATION, bearer(senderToken)),
                404, "ORDER_NOT_FOUND");
        errorOf(post("/api/v1/orders/999999/grab").header(HttpHeaders.AUTHORIZATION, bearer(riderToken)),
                404, "ORDER_NOT_FOUND");
    }

    @Test
    void concurrentGrabOnlyOneSucceeds() throws Exception {
        long id = createOrder("1.2");
        pay(id);
        AuthUser firstRider = AuthUser.from(rider);
        AuthUser secondRider = AuthUser.from(otherRider);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        try {
            Callable<Object> first = () -> {
                ready.countDown();
                start.await();
                try {
                    return riderService.grab(firstRider, id);
                } catch (ApiException exception) {
                    return exception;
                }
            };
            Callable<Object> second = () -> {
                ready.countDown();
                start.await();
                try {
                    return riderService.grab(secondRider, id);
                } catch (ApiException exception) {
                    return exception;
                }
            };
            Future<Object> firstFuture = executor.submit(first);
            Future<Object> secondFuture = executor.submit(second);
            ready.await();
            start.countDown();
            List<Object> results = List.of(firstFuture.get(), secondFuture.get());

            long successes = results.stream().filter(OrderDto.class::isInstance).count();
            long conflicts = results.stream()
                    .filter(ApiException.class::isInstance)
                    .map(ApiException.class::cast)
                    .filter(exception -> exception.getErrorCode() == ErrorCode.ORDER_ALREADY_TAKEN)
                    .count();
            assertThat(successes).isEqualTo(1);
            assertThat(conflicts).isEqualTo(1);
        } finally {
            executor.shutdownNow();
        }
    }

    private User saveUser(String phone, String nickname, Role role, SenderType senderType, RiderStatus riderStatus) {
        LocalDateTime createdAt = LocalDateTime.of(2026, 1, 1, 12, 0, 0);
        return userRepository.save(new User(phone, "hash", nickname, role, senderType, riderStatus,
                UserStatus.ACTIVE, createdAt, createdAt));
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }

    private String quoteBody(double weightKg) {
        return """
                {"pickupDistrictId":%d,"deliveryDistrictId":%d,"weightKg":%s}
                """.formatted(center.getId(), east.getId(), weightKg);
    }

    private String createBody(double weightKg) {
        return createBody(weightKg, null);
    }

    private String createBody(double weightKg, String expectedPickupTime) {
        String expected = expectedPickupTime == null ? "" : ",\"expectedPickupTime\":\"" + expectedPickupTime + "\"";
        return """
                {
                  "pickupDistrictId": %d,
                  "pickupAddress": "中心区人民路 88 号",
                  "pickupContact": "张三",
                  "pickupPhone": "13800000001",
                  "deliveryDistrictId": %d,
                  "deliveryAddress": "东城区建设街 12 号",
                  "receiverName": "李四",
                  "receiverPhone": "13900000001",
                  "itemCategory": "DOCUMENT",
                  "itemDescription": "合同文件一份",
                  "weightKg": %s,
                  "note": "请轻拿轻放"%s
                }
                """.formatted(center.getId(), east.getId(), weightKg, expected);
    }

    private long createOrder(String weightKg) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/orders")
                        .header(HttpHeaders.AUTHORIZATION, bearer(senderToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody(Double.parseDouble(weightKg))))
                .andExpect(status().isOk())
                .andReturn();
        return ((Number) JsonPath.read(result.getResponse().getContentAsString(), "$.data.id")).longValue();
    }

    private MvcResult pay(long id) throws Exception {
        return mockMvc.perform(post("/api/v1/orders/{id}/pay", id)
                        .header(HttpHeaders.AUTHORIZATION, bearer(senderToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("OK"))
                .andExpect(jsonPath("$.data.status").value("WAITING_RIDER"))
                .andExpect(jsonPath("$.data.paymentStatus").value("PAID"))
                .andReturn();
    }

    private void postQuoteExpectError(String token, String body, int expectedStatus, String expectedCode)
            throws Exception {
        mockMvc.perform(post("/api/v1/orders/quote")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().is(expectedStatus))
                .andExpect(jsonPath("$.code").value(expectedCode))
                .andExpect(jsonPath("$.data").value(nullValue()));
    }

    private void postCreateExpectError(String token, String body, int expectedStatus, String expectedCode)
            throws Exception {
        mockMvc.perform(post("/api/v1/orders")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().is(expectedStatus))
                .andExpect(jsonPath("$.code").value(expectedCode))
                .andExpect(jsonPath("$.data").value(nullValue()));
    }

    private void errorOf(org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder request,
                         int expectedStatus, String expectedCode) throws Exception {
        mockMvc.perform(request)
                .andExpect(status().is(expectedStatus))
                .andExpect(jsonPath("$.code").value(expectedCode))
                .andExpect(jsonPath("$.data").value(nullValue()));
    }
}
