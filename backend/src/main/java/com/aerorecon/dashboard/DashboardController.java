package com.aerorecon.dashboard;

import com.aerorecon.common.ApiResponse;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final JdbcTemplate jdbcTemplate;

    public DashboardController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @GetMapping("/summary")
    public ApiResponse<Map<String, Object>> summary() {
        Map<String, Object> data = Map.of(
                "orders", count("travel_order"),
                "payments", count("payment_txn"),
                "refunds", count("refund_txn"),
                "settlements", count("settlement_record"),
                "batches", count("reconcile_batch"),
                "discrepancies", count("reconcile_discrepancy"),
                "openDiscrepancies", jdbcTemplate.queryForObject("select count(*) from reconcile_discrepancy where status <> 'CLOSED'", Integer.class)
        );
        return ApiResponse.ok(data);
    }

    private int count(String table) {
        Integer count = jdbcTemplate.queryForObject("select count(*) from " + table, Integer.class);
        return count == null ? 0 : count;
    }
}

