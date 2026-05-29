package com.aerorecon.ai;

import com.aerorecon.audit.AuditService;
import com.aerorecon.discrepancy.DiscrepancyDetail;
import com.aerorecon.discrepancy.DiscrepancyService;
import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AiAnalysisService {

    private final JdbcTemplate jdbcTemplate;
    private final DiscrepancyService discrepancyService;
    private final AuditService auditService;
    private final String modelName;

    public AiAnalysisService(JdbcTemplate jdbcTemplate,
                             DiscrepancyService discrepancyService,
                             AuditService auditService,
                             @Value("${app.ai.model-name}") String modelName) {
        this.jdbcTemplate = jdbcTemplate;
        this.discrepancyService = discrepancyService;
        this.auditService = auditService;
        this.modelName = modelName;
    }

    @Transactional
    public AiAnalysisResult generate(String discrepancyNo) {
        DiscrepancyDetail detail = discrepancyService.getDiscrepancy(discrepancyNo);
        AiAnalysisResult result = mockAnalyze(detail);
        String outputJson = """
                {
                  "summary": "%s",
                  "possibleReason": "%s",
                  "matchedRuleIds": ["%s"],
                  "suggestedAction": "%s",
                  "requiresHumanReview": %s,
                  "evidenceSufficiency": "%s"
                }
                """.formatted(
                escape(result.summary()),
                escape(result.possibleReason()),
                result.matchedRuleIds().isEmpty() ? "" : result.matchedRuleIds().get(0),
                escape(result.suggestedAction()),
                result.requiresHumanReview(),
                result.evidenceSufficiency()
        );
        Long id = jdbcTemplate.queryForObject("""
                insert into ai_analysis_record(discrepancy_no, request_id, model_name, prompt_version, input_snapshot, retrieved_rules, output_json, status)
                values (?, ?, ?, 'p0-mock-v1', ?::jsonb, '[]'::jsonb, ?::jsonb, 'SUCCESS')
                returning id
                """, Long.class, discrepancyNo, UUID.randomUUID().toString(), modelName,
                "{\"discrepancyNo\":\"" + discrepancyNo + "\",\"errorType\":\"" + detail.errorType() + "\"}", outputJson);
        jdbcTemplate.update("update reconcile_discrepancy set status = 'AI_ANALYZED', updated_at = now() where discrepancy_no = ?", discrepancyNo);
        auditService.record("DISCREPANCY", discrepancyNo, "AI_ANALYZE", "system",
                "{\"status\":\"" + detail.status() + "\"}", "{\"status\":\"AI_ANALYZED\"}", "Generated mock structured AI analysis.");
        return new AiAnalysisResult(id == null ? 0 : id, discrepancyNo, modelName, result.summary(), result.possibleReason(),
                result.matchedRuleIds(), result.suggestedAction(), result.requiresHumanReview(), result.evidenceSufficiency());
    }

    private AiAnalysisResult mockAnalyze(DiscrepancyDetail detail) {
        return switch (detail.errorType()) {
            case "AMOUNT_MISMATCH" -> new AiAnalysisResult(0, detail.discrepancyNo(), modelName,
                    "订单应付金额与成功支付金额不一致。",
                    "成功支付流水合计金额和订单应付金额存在差异，需要复核是否存在部分支付、渠道回调遗漏或订单金额变更。",
                    List.of("RULE_AMOUNT_001"),
                    "建议运营核对订单金额变更记录，并让财务复核差异金额。",
                    true,
                    "MEDIUM");
            case "DUPLICATE_PAYMENT" -> new AiAnalysisResult(0, detail.discrepancyNo(), modelName,
                    "该订单存在重复支付风险。",
                    "同一订单出现多笔成功支付，且成功支付总额超过订单应付金额。",
                    List.of("RULE_DUP_PAY_001"),
                    "建议先冻结自动处理，确认重复支付后发起退款或渠道冲正流程。",
                    true,
                    "HIGH");
            case "REFUND_UNMATCHED" -> new AiAnalysisResult(0, detail.discrepancyNo(), modelName,
                    "退款流水无法匹配有效原支付。",
                    "退款指向的原支付不存在、未成功，或退款金额超过原支付金额。",
                    List.of("RULE_REFUND_001"),
                    "建议人工核对渠道退款号与原支付流水，必要时联系渠道确认。",
                    true,
                    "HIGH");
            default -> new AiAnalysisResult(0, detail.discrepancyNo(), modelName,
                    "差错需要人工进一步确认。",
                    "首版模拟分析暂未覆盖该差错类型。",
                    List.of(),
                    "建议补充规则文档后重新生成分析。",
                    true,
                    "LOW");
        };
    }

    private String escape(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}

