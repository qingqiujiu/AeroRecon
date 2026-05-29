package com.aerorecon.ai;

import java.util.List;

public record AiAnalysisResult(
        long id,
        String discrepancyNo,
        String modelName,
        String summary,
        String possibleReason,
        List<String> matchedRuleIds,
        String suggestedAction,
        boolean requiresHumanReview,
        String evidenceSufficiency
) {
}

