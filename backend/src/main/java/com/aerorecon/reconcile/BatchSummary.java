package com.aerorecon.reconcile;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record BatchSummary(
        String batchNo,
        LocalDate bizDate,
        String status,
        int totalOrders,
        int totalPayments,
        int totalRefunds,
        int totalSettlements,
        int discrepancyCount,
        LocalDateTime startedAt,
        LocalDateTime finishedAt
) {
}

