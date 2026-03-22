package com.lseg.publisher.workflow;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.lseg.publisher.persistence.WorkflowPhase;

import java.time.Instant;
import java.util.UUID;

/**
 * Immutable snapshot published to Solace and applied to the optional local read cache.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record WorkflowStatusEvent(
        String basketName,
        WorkflowPhase phase,
        String detail,
        Instant lastSuccessAt,
        Instant lastAttemptAt,
        Instant updatedAt,
        Long version,
        String source,
        UUID eventId) {

    public static WorkflowStatusEvent create(
            String basketName,
            WorkflowPhase phase,
            String detail,
            Instant lastSuccessAt,
            Instant lastAttemptAt,
            Instant updatedAt,
            Long version,
            String source) {
        return new WorkflowStatusEvent(
                basketName,
                phase,
                detail,
                lastSuccessAt,
                lastAttemptAt,
                updatedAt,
                version,
                source,
                UUID.randomUUID());
    }
}
