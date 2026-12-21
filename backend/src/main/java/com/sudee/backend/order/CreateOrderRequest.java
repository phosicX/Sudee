package com.sudee.backend.order;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record CreateOrderRequest(
        @NotNull(message = "取件区域不能为空")
        Long pickupDistrictId,

        @NotBlank(message = "取件地址不能为空")
        @Size(max = 200, message = "取件地址最多 200 个字符")
        String pickupAddress,

        @NotBlank(message = "取件联系人不能为空")
        @Size(max = 50, message = "取件联系人最多 50 个字符")
        String pickupContact,

        @NotBlank(message = "取件电话不能为空")
        @Pattern(regexp = "^1[3-9]\\d{9}$", message = "取件电话格式不正确")
        String pickupPhone,

        @NotNull(message = "收件区域不能为空")
        Long deliveryDistrictId,

        @NotBlank(message = "收件地址不能为空")
        @Size(max = 200, message = "收件地址最多 200 个字符")
        String deliveryAddress,

        @NotBlank(message = "收件人姓名不能为空")
        @Size(max = 50, message = "收件人姓名最多 50 个字符")
        String receiverName,

        @NotBlank(message = "收件人电话不能为空")
        @Pattern(regexp = "^1[3-9]\\d{9}$", message = "收件人电话格式不正确")
        String receiverPhone,

        @NotNull(message = "物品类别不能为空")
        ItemCategory itemCategory,

        @NotBlank(message = "物品描述不能为空")
        @Size(max = 200, message = "物品描述最多 200 个字符")
        String itemDescription,

        @NotNull(message = "重量不能为空")
        @DecimalMin(value = "0.10", message = "重量必须在 0.10-50.00 kg 之间")
        @DecimalMax(value = "50.00", message = "重量必须在 0.10-50.00 kg 之间")
        @Digits(integer = 2, fraction = 2, message = "重量最多保留两位小数")
        BigDecimal weightKg,

        String expectedPickupTime,

        @Size(max = 200, message = "备注最多 200 个字符")
        String note) {
}
