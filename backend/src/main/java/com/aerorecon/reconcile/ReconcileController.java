package com.aerorecon.reconcile;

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
@RequestMapping("/api/reconcile/batches")
public class ReconcileController {

    private final ReconcileService reconcileService;

    public ReconcileController(ReconcileService reconcileService) {
        this.reconcileService = reconcileService;
    }

    @PostMapping
    public ApiResponse<BatchSummary> createBatch(@Valid @RequestBody CreateBatchRequest request) {
        return ApiResponse.ok(reconcileService.createBatch(request));
    }

    @PostMapping("/{batchNo}/run")
    public ApiResponse<RunBatchResult> runBatch(@PathVariable String batchNo) {
        return ApiResponse.ok(reconcileService.runBatch(batchNo));
    }

    @GetMapping
    public ApiResponse<List<BatchSummary>> listBatches() {
        return ApiResponse.ok(reconcileService.listBatches());
    }
}

