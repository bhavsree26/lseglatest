package com.lseg.publisher.workflow;

import com.lseg.publisher.persistence.WorkflowPhase;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;

import java.sql.Types;
import java.time.Instant;
import java.time.ZoneOffset;

/**
 * JDBC upserts for workflow rows (no JPA entity load). SQL text is chosen by {@link WorkflowJdbcMutationConfiguration}
 * from {@code spring.datasource.url} or {@code lseg.persistence.vendor}.
 */
public class JdbcWorkflowMutationAdapter implements WorkflowMutationPort {

    private final NamedParameterJdbcTemplate jdbc;
    private final String upsertSql;

    public JdbcWorkflowMutationAdapter(NamedParameterJdbcTemplate jdbc, String upsertSql) {
        this.jdbc = jdbc;
        this.upsertSql = upsertSql;
    }

    @Override
    public void markPublishingStarted(String basketName, Instant now) {
        jdbc.update(
                upsertSql,
                params(basketName, WorkflowPhase.PUBLISHING_TO_LSEG, WorkflowMessages.PUBLISHING_DETAIL, null, now, now));
    }

    @Override
    public void markPublishSucceeded(String basketName, Instant now) {
        jdbc.update(
                upsertSql,
                params(basketName, WorkflowPhase.PUBLISH_OK, null, now, now, now));
    }

    @Override
    public void markPublishFailed(String basketName, String detail, Instant now) {
        jdbc.update(
                upsertSql,
                params(basketName, WorkflowPhase.PUBLISH_FAILED, truncate(detail), null, now, now));
    }

    @Override
    public void markPriceThresholdBreached(String basketName, String detail, Instant now) {
        jdbc.update(
                upsertSql,
                params(basketName, WorkflowPhase.PRICE_THRESHOLD_BREACHED, truncate(detail), null, now, now));
    }

    private static MapSqlParameterSource params(
            String basket,
            WorkflowPhase phase,
            String detail,
            Instant lastSuccess,
            Instant lastAttempt,
            Instant updated) {
        MapSqlParameterSource p = new MapSqlParameterSource();
        p.addValue("basket", basket);
        p.addValue("phase", phase.name());
        if (detail == null) {
            p.addValue("detail", null, Types.VARCHAR);
        } else {
            p.addValue("detail", detail);
        }
        if (lastSuccess == null) {
            p.addValue("lastSuccess", null, Types.TIMESTAMP_WITH_TIMEZONE);
        } else {
            p.addValue("lastSuccess", offsetDateTime(lastSuccess));
        }
        p.addValue("lastAttempt", offsetDateTime(lastAttempt));
        p.addValue("updated", offsetDateTime(updated));
        return p;
    }

    private static java.time.OffsetDateTime offsetDateTime(Instant i) {
        return i.atOffset(ZoneOffset.UTC);
    }

    private static String truncate(String s) {
        if (s == null) {
            return null;
        }
        final int max = 1000;
        return s.length() <= max ? s : s.substring(0, max);
    }
}
