package com.lseg.publisher.persistence;

import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;

@Repository
public class WorkflowStatusRepository {

    private static final String SELECT_ALL = """
            SELECT basket_name, phase, detail, last_success_at, last_attempt_at, updated_at, version
            FROM workflow_status
            """;

    private static final RowMapper<WorkflowStatusEntity> ROW_MAPPER = (rs, rowNum) -> {
        WorkflowStatusEntity e = new WorkflowStatusEntity();
        e.setBasketName(rs.getString("basket_name"));
        e.setPhase(WorkflowPhase.valueOf(rs.getString("phase")));
        e.setDetail(rs.getString("detail"));
        e.setLastSuccessAt(readInstant(rs, "last_success_at"));
        e.setLastAttemptAt(readInstant(rs, "last_attempt_at"));
        e.setUpdatedAt(readInstantRequired(rs, "updated_at"));
        e.setVersion(rs.getLong("version"));
        return e;
    };

    private final NamedParameterJdbcTemplate jdbc;

    public WorkflowStatusRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<WorkflowStatusEntity> findAll() {
        return jdbc.getJdbcTemplate().query(SELECT_ALL, ROW_MAPPER);
    }

    private static Instant readInstant(ResultSet rs, String column) throws SQLException {
        Object v = rs.getObject(column);
        if (v == null) {
            return null;
        }
        return toInstant(v);
    }

    private static Instant readInstantRequired(ResultSet rs, String column) throws SQLException {
        Object v = rs.getObject(column);
        if (v == null) {
            throw new SQLException("NULL value for non-null column: " + column);
        }
        return toInstant(v);
    }

    private static Instant toInstant(Object v) {
        if (v instanceof OffsetDateTime odt) {
            return odt.toInstant();
        }
        if (v instanceof Timestamp ts) {
            return ts.toInstant();
        }
        if (v instanceof Instant i) {
            return i;
        }
        throw new IllegalStateException("Unsupported timestamp JDBC type: " + v.getClass().getName());
    }
}
