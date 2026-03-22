package com.lseg.publisher.workflow;

import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

import static org.assertj.core.api.Assertions.assertThat;

class WorkflowJdbcMutationConfigurationTest {

    @Test
    void resolvesSqlServerFromUrl() {
        MockEnvironment env = new MockEnvironment();
        env.setProperty("spring.datasource.url", "jdbc:sqlserver://localhost:1433;databaseName=x");
        assertThat(WorkflowJdbcMutationConfiguration.resolveUpsertSql(env))
                .isEqualTo(WorkflowJdbcMutationConfiguration.SQLSERVER_MERGE);
    }

    @Test
    void resolvesPostgresFromUrl() {
        MockEnvironment env = new MockEnvironment();
        env.setProperty("spring.datasource.url", "jdbc:postgresql://localhost:5432/x");
        assertThat(WorkflowJdbcMutationConfiguration.resolveUpsertSql(env))
                .isEqualTo(WorkflowJdbcMutationConfiguration.POSTGRES_UPSERT);
    }

    @Test
    void resolvesH2FromUrl() {
        MockEnvironment env = new MockEnvironment();
        env.setProperty("spring.datasource.url", "jdbc:h2:mem:lseg;MODE=PostgreSQL");
        assertThat(WorkflowJdbcMutationConfiguration.resolveUpsertSql(env))
                .isEqualTo(WorkflowJdbcMutationConfiguration.H2_MERGE);
    }

    @Test
    void vendorOverrideWins() {
        MockEnvironment env = new MockEnvironment();
        env.setProperty("spring.datasource.url", "jdbc:postgresql://localhost:5432/x");
        env.setProperty("lseg.persistence.vendor", "sqlserver");
        assertThat(WorkflowJdbcMutationConfiguration.resolveUpsertSql(env))
                .isEqualTo(WorkflowJdbcMutationConfiguration.SQLSERVER_MERGE);
    }
}
