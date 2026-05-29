package com.aerorecon.ai;

import com.aerorecon.common.ApiResponse;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/discrepancies/{discrepancyNo}/ai-analysis")
public class AiAnalysisController {

    private final AiAnalysisService aiAnalysisService;

    public AiAnalysisController(AiAnalysisService aiAnalysisService) {
        this.aiAnalysisService = aiAnalysisService;
    }

    @PostMapping
    public ApiResponse<AiAnalysisResult> analyze(@PathVariable String discrepancyNo) {
        return ApiResponse.ok(aiAnalysisService.generate(discrepancyNo));
    }
}

