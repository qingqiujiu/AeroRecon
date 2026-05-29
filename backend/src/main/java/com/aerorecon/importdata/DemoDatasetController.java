package com.aerorecon.importdata;

import com.aerorecon.common.ApiResponse;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/import")
public class DemoDatasetController {

    private final DemoDatasetService demoDatasetService;

    public DemoDatasetController(DemoDatasetService demoDatasetService) {
        this.demoDatasetService = demoDatasetService;
    }

    @PostMapping("/demo-dataset")
    public ApiResponse<DemoImportResult> importDemoDataset() {
        return ApiResponse.ok(demoDatasetService.importDemoDataset());
    }
}

