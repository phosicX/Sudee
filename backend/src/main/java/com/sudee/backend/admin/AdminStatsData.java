package com.sudee.backend.admin;

import java.math.BigDecimal;
import java.util.Map;

public record AdminStatsData(
        long senderCount,
        long riderApprovedCount,
        long riderPendingCount,
        long orderTotalCount,
        Map<String, Long> orderStatusCounts,
        BigDecimal completionRate,
        long totalTransactionAmount) {
}
