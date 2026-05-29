package com.aerorecon.audit;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class AuditService {

    private final JdbcTemplate jdbcTemplate;

    public AuditService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void record(String entityType, String entityId, String action, String operator, String beforeState, String afterState, String remark) {
        jdbcTemplate.update("""
                insert into audit_log(entity_type, entity_id, action, operator, before_state, after_state, remark)
                values (?, ?, ?, ?, ?::jsonb, ?::jsonb, ?)
                """, entityType, entityId, action, operator, beforeState, afterState, remark);
    }
}

