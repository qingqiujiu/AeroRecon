package com.aerorecon.importdata;

public record DemoImportResult(
        int orders,
        int payments,
        int refunds,
        int settlements,
        int rules
) {
}

