package com.aerorecon.discrepancy;

import com.aerorecon.audit.AuditService;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DiscrepancyService {

    private static final Set<String> ALLOWED_STATUSES = Set.of(
            "NEW", "AI_ANALYZED", "WAIT_CHANNEL_CONFIRM", "WAIT_FINANCE_ADJUST", "CONFIRMED", "CLOSED", "ESCALATED"
    );

    private final JdbcTemplate jdbcTemplate;
    private final AuditService auditService;

    public DiscrepancyService(JdbcTemplate jdbcTemplate, AuditService auditService) {
        this.jdbcTemplate = jdbcTemplate;
        this.auditService = auditService;
    }

    public List<DiscrepancySummary> listDiscrepancies() {
        return jdbcTemplate.query("""
                select discrepancy_no, batch_no, error_type, severity, order_no, diff_amount, status, created_at
                from reconcile_discrepancy
                order by created_at desc
                """, this::mapSummary);
    }

    public DiscrepancyDetail getDiscrepancy(String discrepancyNo) {
        List<DiscrepancyDetail> rows = jdbcTemplate.query("""
                select discrepancy_no, batch_no, error_type, severity, order_no, payment_no, refund_no, settlement_no,
                       expected_amount, actual_amount, diff_amount, status, evidence_snapshot::text,
                       created_at, updated_at
                from reconcile_discrepancy
                where discrepancy_no = ?
                """, this::mapDetail, discrepancyNo);
        if (rows.isEmpty()) {
            throw new IllegalArgumentException("Discrepancy not found: " + discrepancyNo);
        }
        DiscrepancyDetail base = rows.get(0);
        Map<String, Object> order = nullableSingle("select * from travel_order where order_no = ?", base.orderNo());
        List<Map<String, Object>> payments = jdbcTemplate.queryForList("select * from payment_txn where order_no = ? order by paid_at", base.orderNo());
        List<Map<String, Object>> refunds = jdbcTemplate.queryForList("select * from refund_txn where order_no = ? order by refunded_at", base.orderNo());
        List<Map<String, Object>> settlements = jdbcTemplate.queryForList("select * from settlement_record where order_no = ? order by settlement_date", base.orderNo());
        return new DiscrepancyDetail(base.discrepancyNo(), base.batchNo(), base.errorType(), base.severity(), base.orderNo(),
                base.paymentNo(), base.refundNo(), base.settlementNo(), base.expectedAmount(), base.actualAmount(),
                base.diffAmount(), base.status(), base.evidenceSnapshot(), order, payments, refunds, settlements,
                base.createdAt(), base.updatedAt());
    }

    @Transactional
    public DiscrepancyDetail handleAction(String discrepancyNo, DiscrepancyActionRequest request) {
        if (!ALLOWED_STATUSES.contains(request.targetStatus())) {
            throw new IllegalArgumentException("Unsupported target status: " + request.targetStatus());
        }
        DiscrepancyDetail before = getDiscrepancy(discrepancyNo);
        jdbcTemplate.update("""
                update reconcile_discrepancy
                set status = ?, updated_at = now()
                where discrepancy_no = ?
                """, request.targetStatus(), discrepancyNo);
        String operator = request.operator() == null || request.operator().isBlank() ? "operator" : request.operator();
        auditService.record("DISCREPANCY", discrepancyNo, request.action(), operator,
                "{\"status\":\"" + before.status() + "\"}",
                "{\"status\":\"" + request.targetStatus() + "\"}",
                request.remark());
        return getDiscrepancy(discrepancyNo);
    }

    private DiscrepancySummary mapSummary(ResultSet rs, int rowNum) throws SQLException {
        return new DiscrepancySummary(
                rs.getString("discrepancy_no"),
                rs.getString("batch_no"),
                rs.getString("error_type"),
                rs.getString("severity"),
                rs.getString("order_no"),
                rs.getBigDecimal("diff_amount"),
                rs.getString("status"),
                rs.getTimestamp("created_at").toLocalDateTime()
        );
    }

    private DiscrepancyDetail mapDetail(ResultSet rs, int rowNum) throws SQLException {
        return new DiscrepancyDetail(
                rs.getString("discrepancy_no"),
                rs.getString("batch_no"),
                rs.getString("error_type"),
                rs.getString("severity"),
                rs.getString("order_no"),
                rs.getString("payment_no"),
                rs.getString("refund_no"),
                rs.getString("settlement_no"),
                rs.getBigDecimal("expected_amount"),
                rs.getBigDecimal("actual_amount"),
                rs.getBigDecimal("diff_amount"),
                rs.getString("status"),
                rs.getString("evidence_snapshot"),
                null,
                List.of(),
                List.of(),
                List.of(),
                rs.getTimestamp("created_at").toLocalDateTime(),
                rs.getTimestamp("updated_at").toLocalDateTime()
        );
    }

    private Map<String, Object> nullableSingle(String sql, Object... args) {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql, args);
        return rows.isEmpty() ? Map.of() : rows.get(0);
    }
}

