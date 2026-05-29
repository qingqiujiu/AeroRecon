package com.aerorecon.reconcile;

import com.aerorecon.audit.AuditService;
import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReconcileService {

    private final JdbcTemplate jdbcTemplate;
    private final AuditService auditService;

    public ReconcileService(JdbcTemplate jdbcTemplate, AuditService auditService) {
        this.jdbcTemplate = jdbcTemplate;
        this.auditService = auditService;
    }

    @Transactional
    public BatchSummary createBatch(CreateBatchRequest request) {
        String batchNo = "BATCH" + DateTimeFormatter.ofPattern("yyyyMMddHHmmss").format(LocalDateTime.now());
        String operator = request.createdBy() == null || request.createdBy().isBlank() ? "operator" : request.createdBy();
        jdbcTemplate.update("""
                insert into reconcile_batch(batch_no, biz_date, status, total_orders, total_payments, total_refunds, total_settlements, created_by)
                values (
                    ?, ?, 'CREATED',
                    (select count(*) from travel_order),
                    (select count(*) from payment_txn),
                    (select count(*) from refund_txn),
                    (select count(*) from settlement_record),
                    ?
                )
                """, batchNo, request.bizDate(), operator);
        auditService.record("BATCH", batchNo, "CREATE", operator, "{}", "{\"status\":\"CREATED\"}", "Created reconcile batch.");
        return getBatch(batchNo);
    }

    @Transactional
    public RunBatchResult runBatch(String batchNo) {
        BatchSummary batch = getBatch(batchNo);
        jdbcTemplate.update("delete from reconcile_discrepancy where batch_no = ?", batchNo);
        jdbcTemplate.update("update reconcile_batch set status = 'RUNNING', started_at = now(), finished_at = null where batch_no = ?", batchNo);

        AtomicInteger sequence = new AtomicInteger(1);
        int amountMismatch = generateAmountMismatch(batchNo, sequence);
        int duplicatePayment = generateDuplicatePayment(batchNo, sequence);
        int refundUnmatched = generateRefundUnmatched(batchNo, sequence);
        int total = amountMismatch + duplicatePayment + refundUnmatched;

        jdbcTemplate.update("""
                update reconcile_batch
                set status = 'COMPLETED', discrepancy_count = ?, finished_at = now()
                where batch_no = ?
                """, total, batchNo);
        auditService.record("BATCH", batchNo, "RUN", "operator", "{\"status\":\"" + batch.status() + "\"}", "{\"status\":\"COMPLETED\",\"discrepancies\":" + total + "}", "Executed deterministic reconciliation.");
        return new RunBatchResult(batchNo, amountMismatch, duplicatePayment, refundUnmatched, total);
    }

    public List<BatchSummary> listBatches() {
        return jdbcTemplate.query("""
                select batch_no, biz_date, status, total_orders, total_payments, total_refunds, total_settlements,
                       discrepancy_count, started_at, finished_at
                from reconcile_batch
                order by created_at desc
                """, this::mapBatch);
    }

    public BatchSummary getBatch(String batchNo) {
        List<BatchSummary> batches = jdbcTemplate.query("""
                select batch_no, biz_date, status, total_orders, total_payments, total_refunds, total_settlements,
                       discrepancy_count, started_at, finished_at
                from reconcile_batch
                where batch_no = ?
                """, this::mapBatch, batchNo);
        if (batches.isEmpty()) {
            throw new IllegalArgumentException("Batch not found: " + batchNo);
        }
        return batches.get(0);
    }

    private int generateAmountMismatch(String batchNo, AtomicInteger sequence) {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList("""
                select o.order_no,
                       o.order_amount as expected_amount,
                       coalesce(sum(p.amount) filter (where p.payment_status = 'SUCCESS'), 0) as actual_amount
                from travel_order o
                left join payment_txn p on p.order_no = o.order_no
                group by o.order_no, o.order_amount
                having o.order_amount <> coalesce(sum(p.amount) filter (where p.payment_status = 'SUCCESS'), 0)
                """);
        rows.forEach(row -> insertDiscrepancy(
                batchNo,
                sequence.getAndIncrement(),
                "AMOUNT_MISMATCH",
                "HIGH",
                text(row.get("order_no")),
                null,
                null,
                null,
                number(row.get("expected_amount")),
                number(row.get("actual_amount")),
                number(row.get("actual_amount")).subtract(number(row.get("expected_amount"))),
                "{\"rule\":\"RULE_AMOUNT_001\",\"reason\":\"Order amount differs from successful payment sum.\"}"
        ));
        return rows.size();
    }

    private int generateDuplicatePayment(String batchNo, AtomicInteger sequence) {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList("""
                select o.order_no,
                       o.order_amount as expected_amount,
                       sum(p.amount) as actual_amount,
                       count(*) as payment_count
                from travel_order o
                join payment_txn p on p.order_no = o.order_no and p.payment_status = 'SUCCESS'
                group by o.order_no, o.order_amount
                having count(*) > 1 and sum(p.amount) > o.order_amount
                """);
        rows.forEach(row -> insertDiscrepancy(
                batchNo,
                sequence.getAndIncrement(),
                "DUPLICATE_PAYMENT",
                "HIGH",
                text(row.get("order_no")),
                null,
                null,
                null,
                number(row.get("expected_amount")),
                number(row.get("actual_amount")),
                number(row.get("actual_amount")).subtract(number(row.get("expected_amount"))),
                "{\"rule\":\"RULE_DUP_PAY_001\",\"reason\":\"Multiple successful payments exceed order amount.\",\"paymentCount\":" + row.get("payment_count") + "}"
        ));
        return rows.size();
    }

    private int generateRefundUnmatched(String batchNo, AtomicInteger sequence) {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList("""
                select r.refund_no, r.order_no, r.payment_no, r.refund_amount,
                       p.amount as payment_amount,
                       p.payment_status
                from refund_txn r
                left join payment_txn p on p.payment_no = r.payment_no
                where r.refund_status = 'SUCCESS'
                  and (p.payment_no is null or p.payment_status <> 'SUCCESS' or r.refund_amount > p.amount)
                """);
        rows.forEach(row -> {
            BigDecimal expected = row.get("payment_amount") == null ? BigDecimal.ZERO : number(row.get("payment_amount"));
            BigDecimal actual = number(row.get("refund_amount"));
            insertDiscrepancy(
                    batchNo,
                    sequence.getAndIncrement(),
                    "REFUND_UNMATCHED",
                    "MEDIUM",
                    text(row.get("order_no")),
                    text(row.get("payment_no")),
                    text(row.get("refund_no")),
                    null,
                    expected,
                    actual,
                    actual.subtract(expected),
                    "{\"rule\":\"RULE_REFUND_001\",\"reason\":\"Refund cannot match a successful original payment or exceeds original amount.\"}"
            );
        });
        return rows.size();
    }

    private void insertDiscrepancy(String batchNo, int sequence, String errorType, String severity, String orderNo, String paymentNo,
                                   String refundNo, String settlementNo, BigDecimal expectedAmount, BigDecimal actualAmount,
                                   BigDecimal diffAmount, String evidenceJson) {
        String discrepancyNo = batchNo + "-D" + String.format("%03d", sequence);
        jdbcTemplate.update("""
                insert into reconcile_discrepancy(
                    discrepancy_no, batch_no, error_type, severity, order_no, payment_no, refund_no, settlement_no,
                    expected_amount, actual_amount, diff_amount, status, evidence_snapshot
                )
                values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'NEW', ?::jsonb)
                """, discrepancyNo, batchNo, errorType, severity, orderNo, paymentNo, refundNo, settlementNo,
                expectedAmount, actualAmount, diffAmount, evidenceJson);
    }

    private BatchSummary mapBatch(ResultSet rs, int rowNum) throws SQLException {
        return new BatchSummary(
                rs.getString("batch_no"),
                rs.getDate("biz_date").toLocalDate(),
                rs.getString("status"),
                rs.getInt("total_orders"),
                rs.getInt("total_payments"),
                rs.getInt("total_refunds"),
                rs.getInt("total_settlements"),
                rs.getInt("discrepancy_count"),
                rs.getTimestamp("started_at") == null ? null : rs.getTimestamp("started_at").toLocalDateTime(),
                rs.getTimestamp("finished_at") == null ? null : rs.getTimestamp("finished_at").toLocalDateTime()
        );
    }

    private String text(Object value) {
        return value == null ? null : value.toString();
    }

    private BigDecimal number(Object value) {
        if (value instanceof BigDecimal decimal) {
            return decimal;
        }
        return new BigDecimal(value.toString());
    }
}

