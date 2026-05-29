package com.aerorecon.discrepancy;

import com.aerorecon.common.ApiResponse;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/discrepancies")
public class DiscrepancyController {

    private final DiscrepancyService discrepancyService;

    public DiscrepancyController(DiscrepancyService discrepancyService) {
        this.discrepancyService = discrepancyService;
    }

    @GetMapping
    public ApiResponse<List<DiscrepancySummary>> listDiscrepancies() {
        return ApiResponse.ok(discrepancyService.listDiscrepancies());
    }

    @GetMapping("/{discrepancyNo}")
    public ApiResponse<DiscrepancyDetail> getDiscrepancy(@PathVariable String discrepancyNo) {
        return ApiResponse.ok(discrepancyService.getDiscrepancy(discrepancyNo));
    }

    @PostMapping("/{discrepancyNo}/actions")
    public ApiResponse<DiscrepancyDetail> handleAction(@PathVariable String discrepancyNo,
                                                       @Valid @RequestBody DiscrepancyActionRequest request) {
        return ApiResponse.ok(discrepancyService.handleAction(discrepancyNo, request));
    }
}

