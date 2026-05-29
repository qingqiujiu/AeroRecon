package com.aerorecon.discrepancy;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record DiscrepancySummary(
        String discrepancyNo,
        String batchNo,
        String errorType,
        String severity,
        String orderNo,
        BigDecimal diffAmount,
        String status,
        LocalDateTime createdAt
) {
}

