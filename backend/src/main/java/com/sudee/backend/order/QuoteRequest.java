package com.sudee.backend.order;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record QuoteRequest(
        @NotNull(message = "取件区域不能为空")
        Long pickupDistrictId,

        @NotNull(message = "收件区域不能为空")
        Long deliveryDistrictId,

        @NotNull(message = "重量不能为空")
        @DecimalMin(value = "0.10", message = "重量必须在 0.10-50.00 kg 之间")
        @DecimalMax(value = "50.00", message = "重量必须在 0.10-50.00 kg 之间")
        @Digits(integer = 2, fraction = 2, message = "重量最多保留两位小数")
        BigDecimal weightKg) {
}
