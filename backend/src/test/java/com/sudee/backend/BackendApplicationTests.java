package com.sudee.backend;

import com.sudee.backend.district.DistrictRepository;
import com.sudee.backend.order.OrderRepository;
import com.sudee.backend.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@SpringBootTest(properties = {
        "spring.autoconfigure.exclude=org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration,"
                + "org.springframework.boot.hibernate.autoconfigure.HibernateJpaAutoConfiguration,"
                + "org.springframework.boot.data.jpa.autoconfigure.DataJpaRepositoriesAutoConfiguration"
})
class BackendApplicationTests {

    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private DistrictRepository districtRepository;

    @MockitoBean
    private OrderRepository orderRepository;

    @Test
    void contextLoads() {
    }

}
