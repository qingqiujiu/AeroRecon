package com.aerorecon.discrepancy;

import jakarta.validation.constraints.NotBlank;

public record DiscrepancyActionRequest(
        @NotBlank(message = "action is required") String action,
        @NotBlank(message = "targetStatus is required") String targetStatus,
        String operator,
        String remark
) {
}

