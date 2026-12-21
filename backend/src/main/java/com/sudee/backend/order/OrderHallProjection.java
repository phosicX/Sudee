package com.sudee.backend.order;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 订单大厅摘要查询投影：只读取大厅需要的字段，不加载地址、联系人、电话与备注。
 */
public interface OrderHallProjection {

    Long getId();

    OrderStatus getStatus();

    Long getPickupDistrictId();

    String getPickupDistrictName();

    Long getDeliveryDistrictId();

    String getDeliveryDistrictName();

    int getDistanceKm();

    BigDecimal getWeightKg();

    ItemCategory getItemCategory();

    String getItemDescription();

    LocalDateTime getExpectedPickupTime();

    int getTotalAmount();

    LocalDateTime getCreatedAt();
}
