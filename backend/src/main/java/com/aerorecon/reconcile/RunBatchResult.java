package com.aerorecon.reconcile;

public record RunBatchResult(
        String batchNo,
        int amountMismatchCount,
        int duplicatePaymentCount,
        int refundUnmatchedCount,
        int totalDiscrepancies
) {
}

