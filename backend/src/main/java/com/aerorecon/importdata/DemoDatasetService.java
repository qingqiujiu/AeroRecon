package com.aerorecon.importdata;

import com.aerorecon.audit.AuditService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DemoDatasetService {

    private final JdbcTemplate jdbcTemplate;
    private final AuditService auditService;

    public DemoDatasetService(JdbcTemplate jdbcTemplate, AuditService auditService) {
        this.jdbcTemplate = jdbcTemplate;
        this.auditService = auditService;
    }

    @Transactional
    public DemoImportResult importDemoDataset() {
        clearDemoData();
        insertOrders();
        insertPayments();
        insertRefunds();
        insertSettlements();
        insertRules();
        auditService.record("DEMO_DATASET", "default", "IMPORT", "system", "{}", "{\"status\":\"IMPORTED\"}", "Imported built-in demo dataset.");
        return new DemoImportResult(8, 10, 3, 6, 6);
    }

    private void clearDemoData() {
        jdbcTemplate.update("delete from audit_log");
        jdbcTemplate.update("delete from ai_analysis_record");
        jdbcTemplate.update("delete from reconcile_discrepancy");
        jdbcTemplate.update("delete from reconcile_batch");
        jdbcTemplate.update("delete from rule_chunk");
        jdbcTemplate.update("delete from rule_document");
        jdbcTemplate.update("delete from settlement_record");
        jdbcTemplate.update("delete from refund_txn");
        jdbcTemplate.update("delete from payment_txn");
        jdbcTemplate.update("delete from travel_order");
    }

    private void insertOrders() {
        jdbcTemplate.batchUpdate("""
                insert into travel_order(order_no, pnr, passenger_name, flight_no, depart_date, channel, order_amount, paid_amount, ticket_status, order_status, created_at, updated_at)
                values (?, ?, ?, ?, current_date + ?::int, ?, ?, ?, ?, ?, now(), now())
                """, java.util.List.of(
                new Object[]{"AR202605270001", "PNA8K2", "Lin Chen", "CA1831", 7, "APP", 1280.00, 1280.00, "TICKETED", "PAID"},
                new Object[]{"AR202605270002", "QZ19MA", "Mei Zhou", "MU5102", 8, "OTA", 960.00, 900.00, "TICKETED", "PAID"},
                new Object[]{"AR202605270003", "XE72PL", "Hao Wang", "CZ3105", 9, "APP", 780.00, 1560.00, "TICKETED", "PAID"},
                new Object[]{"AR202605270004", "LK44NT", "Yun Li", "HU7608", 10, "AGENT", 640.00, 640.00, "TICKETED", "REFUNDED"},
                new Object[]{"AR202605270005", "DF02WX", "Rui Sun", "3U8821", 11, "OTA", 1120.00, 1120.00, "NOT_TICKETED", "PAID"},
                new Object[]{"AR202605270006", "RT91CD", "Ning Xu", "MF8120", 12, "APP", 430.00, 430.00, "TICKETED", "PAID"},
                new Object[]{"AR202605270007", "AA73QP", "Kai Zhao", "ZH9110", 13, "AGENT", 1580.00, 1580.00, "TICKETED", "PAID"},
                new Object[]{"AR202605270008", "BV61LS", "Tao He", "HO1256", 14, "OTA", 520.00, 520.00, "CANCELED", "REFUNDED"}
        ));
    }

    private void insertPayments() {
        jdbcTemplate.batchUpdate("""
                insert into payment_txn(payment_no, order_no, channel_trade_no, pay_channel, amount, payment_status, paid_at, raw_payload)
                values (?, ?, ?, ?, ?, ?, now() - (?::int * interval '1 hour'), '{}'::jsonb)
                """, java.util.List.of(
                new Object[]{"PAY202605270001", "AR202605270001", "CHAPP001", "ALIPAY", 1280.00, "SUCCESS", 30},
                new Object[]{"PAY202605270002", "AR202605270002", "CHOTA002", "CARD", 900.00, "SUCCESS", 29},
                new Object[]{"PAY202605270003", "AR202605270003", "CHAPP003A", "WECHAT", 780.00, "SUCCESS", 28},
                new Object[]{"PAY202605270004", "AR202605270003", "CHAPP003B", "WECHAT", 780.00, "SUCCESS", 27},
                new Object[]{"PAY202605270005", "AR202605270004", "CHAGT004", "CARD", 640.00, "SUCCESS", 26},
                new Object[]{"PAY202605270006", "AR202605270005", "CHOTA005", "ALIPAY", 1120.00, "SUCCESS", 25},
                new Object[]{"PAY202605270007", "AR202605270006", "CHAPP006", "ALIPAY", 430.00, "SUCCESS", 24},
                new Object[]{"PAY202605270008", "AR202605270007", "CHAGT007", "CARD", 1580.00, "SUCCESS", 23},
                new Object[]{"PAY202605270009", "AR202605270008", "CHOTA008", "WECHAT", 520.00, "SUCCESS", 22},
                new Object[]{"PAY202605270010", "AR202605270002", "CHOTA002F", "CARD", 60.00, "FAILED", 21}
        ));
    }

    private void insertRefunds() {
        jdbcTemplate.batchUpdate("""
                insert into refund_txn(refund_no, order_no, payment_no, channel_refund_no, refund_amount, refund_status, refunded_at, reason, raw_payload)
                values (?, ?, ?, ?, ?, ?, now() - (?::int * interval '1 hour'), ?, '{}'::jsonb)
                """, java.util.List.of(
                new Object[]{"REF202605270001", "AR202605270004", "PAY202605270005", "RCHAGT004", 640.00, "SUCCESS", 18, "Voluntary refund"},
                new Object[]{"REF202605270002", "AR202605270008", "PAY_NOT_EXISTS", "RCHOTA008", 520.00, "SUCCESS", 16, "Channel callback missing original payment"},
                new Object[]{"REF202605270003", "AR202605270006", "PAY202605270007", "RCHAPP006", 500.00, "SUCCESS", 15, "Refund amount exceeds original payment"}
        ));
    }

    private void insertSettlements() {
        jdbcTemplate.batchUpdate("""
                insert into settlement_record(settlement_no, channel, channel_trade_no, order_no, gross_amount, fee_amount, net_amount, settlement_date, settlement_status)
                values (?, ?, ?, ?, ?, ?, ?, current_date - ?::int, ?)
                """, java.util.List.of(
                new Object[]{"SET202605270001", "APP", "CHAPP001", "AR202605270001", 1280.00, 7.68, 1272.32, 1, "SETTLED"},
                new Object[]{"SET202605270002", "OTA", "CHOTA002", "AR202605270002", 900.00, 9.00, 891.00, 1, "SETTLED"},
                new Object[]{"SET202605270003", "APP", "CHAPP003A", "AR202605270003", 780.00, 4.68, 775.32, 1, "SETTLED"},
                new Object[]{"SET202605270004", "APP", "CHAPP003B", "AR202605270003", 780.00, 4.68, 775.32, 1, "SETTLED"},
                new Object[]{"SET202605270005", "AGENT", "CHAGT004", "AR202605270004", 640.00, 9.60, 630.40, 1, "SETTLED"},
                new Object[]{"SET202605270006", "OTA", "CHOTA005", "AR202605270005", 1120.00, 11.20, 1108.80, 1, "SETTLED"}
        ));
    }

    private void insertRules() {
        jdbcTemplate.batchUpdate("""
                insert into rule_document(rule_code, title, content, category, version, enabled)
                values (?, ?, ?, ?, 'v1', true)
                """, java.util.List.of(
                new Object[]{"RULE_AMOUNT_001", "订单支付金额一致性", "订单应付金额必须等于成功支付流水金额之和。失败或关闭支付不参与金额计算。", "PAYMENT"},
                new Object[]{"RULE_DUP_PAY_001", "重复支付识别", "同一订单出现多笔成功支付且支付总额超过订单应付金额时，应识别为重复支付风险。", "PAYMENT"},
                new Object[]{"RULE_REFUND_001", "退款原支付匹配", "成功退款必须能匹配到成功原支付，且退款金额不得超过原支付金额。", "REFUND"},
                new Object[]{"RULE_SETTLE_001", "T+1 结算", "支付成功后通常应在 T+1 完成渠道结算，超期未结算需要渠道确认。", "SETTLEMENT"},
                new Object[]{"RULE_FEE_APP_001", "APP 手续费", "APP 渠道手续费率为交易金额的 0.6%。", "FEE"},
                new Object[]{"RULE_TICKET_001", "出票支付一致性", "已出票订单必须存在成功支付；支付成功超过 30 分钟仍未出票需要人工确认。", "TICKET"}
        ));
    }
}

