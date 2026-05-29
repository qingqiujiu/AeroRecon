package com.aerorecon.reconcile;

import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

public record CreateBatchRequest(
        @NotNull(message = "bizDate is required") LocalDate bizDate,
        String createdBy
) {
}

