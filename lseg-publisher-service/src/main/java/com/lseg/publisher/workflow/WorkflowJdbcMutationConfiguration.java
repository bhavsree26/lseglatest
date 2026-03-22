package com.lseg.publisher.workflow;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;

/**
 * Registers {@link JdbcWorkflowMutationAdapter} with PostgreSQL-style or SQL Server {@code MERGE} upsert syntax.
 */
@Configuration
@ConditionalOnProperty(
        prefix = "lseg.persistence",
        name = "workflow-status-write-enabled",
        havingValue = "true",
        matchIfMissing = true)
public class WorkflowJdbcMutationConfiguration {

    static final String POSTGRES_UPSERT = """
            INSERT INTO workflow_status (
                basket_name, phase, detail, last_success_at, last_attempt_at, updated_at, version)
            VALUES (
                :basket, CAST(:phase AS VARCHAR), :detail, :lastSuccess, :lastAttempt, :updated, 0)
            ON CONFLICT (basket_name) DO UPDATE SET
                phase = EXCLUDED.phase,
                detail = EXCLUDED.detail,
                last_success_at = COALESCE(EXCLUDED.last_success_at, workflow_status.last_success_at),
                last_attempt_at = EXCLUDED.last_attempt_at,
                updated_at = EXCLUDED.updated_at,
                version = workflow_status.version + 1
            """;

    static final String SQLSERVER_MERGE = """
            MERGE workflow_status AS target
            USING (SELECT :basket AS basket_name) AS src
            ON target.basket_name = src.basket_name
            WHEN MATCHED THEN
              UPDATE SET
                phase = :phase,
                detail = :detail,
                last_success_at = COALESCE(:lastSuccess, target.last_success_at),
                last_attempt_at = :lastAttempt,
                updated_at = :updated,
                version = target.version + 1
            WHEN NOT MATCHED THEN
              INSERT (basket_name, phase, detail, last_success_at, last_attempt_at, updated_at, version)
              VALUES (:basket, :phase, :detail, :lastSuccess, :lastAttempt, :updated, 0);
            """;

    /** H2 does not parse PostgreSQL {@code ON CONFLICT} even with {@code MODE=PostgreSQL}; use {@code MERGE INTO}. */
    static final String H2_MERGE = """
            MERGE INTO workflow_status AS target
            USING (SELECT :basket AS basket_name) AS src
            ON target.basket_name = src.basket_name
            WHEN MATCHED THEN
              UPDATE SET
                phase = :phase,
                detail = :detail,
                last_success_at = COALESCE(:lastSuccess, target.last_success_at),
                last_attempt_at = :lastAttempt,
                updated_at = :updated,
                version = target.version + 1
            WHEN NOT MATCHED THEN
              INSERT (basket_name, phase, detail, last_success_at, last_attempt_at, updated_at, version)
              VALUES (:basket, :phase, :detail, :lastSuccess, :lastAttempt, :updated, 0);
            """;

    @Bean("workflowMutationCore")
    JdbcWorkflowMutationAdapter jdbcWorkflowMutationAdapter(
            NamedParameterJdbcTemplate namedParameterJdbcTemplate, Environment environment) {
        return new JdbcWorkflowMutationAdapter(namedParameterJdbcTemplate, resolveUpsertSql(environment));
    }

    static String resolveUpsertSql(Environment environment) {
        String override = environment.getProperty("lseg.persistence.vendor", "");
        if ("sqlserver".equalsIgnoreCase(override)) {
            return SQLSERVER_MERGE;
        }
        if ("h2".equalsIgnoreCase(override)) {
            return H2_MERGE;
        }
        if ("postgres".equalsIgnoreCase(override) || "postgresql".equalsIgnoreCase(override)) {
            return POSTGRES_UPSERT;
        }
        String url = environment.getProperty("spring.datasource.url", "");
        if (url.startsWith("jdbc:sqlserver:")) {
            return SQLSERVER_MERGE;
        }
        if (url.startsWith("jdbc:h2:")) {
            return H2_MERGE;
        }
        return POSTGRES_UPSERT;
    }
}
