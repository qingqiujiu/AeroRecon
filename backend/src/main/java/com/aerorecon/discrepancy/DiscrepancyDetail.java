package com.aerorecon.discrepancy;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public record DiscrepancyDetail(
        String discrepancyNo,
        String batchNo,
        String errorType,
        String severity,
        String orderNo,
        String paymentNo,
        String refundNo,
        String settlementNo,
        BigDecimal expectedAmount,
        BigDecimal actualAmount,
        BigDecimal diffAmount,
        String status,
        String evidenceSnapshot,
        Map<String, Object> order,
        List<Map<String, Object>> payments,
        List<Map<String, Object>> refunds,
        List<Map<String, Object>> settlements,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}

