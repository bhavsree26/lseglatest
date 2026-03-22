package com.lseg.publisher.persistence;

import java.time.Instant;

/**
 * Row in {@code workflow_status} (JDBC read model; schema from {@code schema.sql} / {@code schema-sqlserver.sql}).
 */
public class WorkflowStatusEntity {

    private String basketName;
    private WorkflowPhase phase;
    private String detail;
    private Instant lastSuccessAt;
    private Instant lastAttemptAt;
    private Instant updatedAt;
    private Long version;

    public String getBasketName() {
        return basketName;
    }

    public void setBasketName(String basketName) {
        this.basketName = basketName;
    }

    public WorkflowPhase getPhase() {
        return phase;
    }

    public void setPhase(WorkflowPhase phase) {
        this.phase = phase;
    }

    public String getDetail() {
        return detail;
    }

    public void setDetail(String detail) {
        this.detail = detail;
    }

    public Instant getLastSuccessAt() {
        return lastSuccessAt;
    }

    public void setLastSuccessAt(Instant lastSuccessAt) {
        this.lastSuccessAt = lastSuccessAt;
    }

    public Instant getLastAttemptAt() {
        return lastAttemptAt;
    }

    public void setLastAttemptAt(Instant lastAttemptAt) {
        this.lastAttemptAt = lastAttemptAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }

    public Long getVersion() {
        return version;
    }

    public void setVersion(Long version) {
        this.version = version;
    }
}
