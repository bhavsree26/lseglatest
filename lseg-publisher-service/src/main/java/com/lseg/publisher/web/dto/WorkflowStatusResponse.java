package com.lseg.publisher.web.dto;

import com.lseg.publisher.persistence.WorkflowPhase;

import java.time.Instant;

public record WorkflowStatusResponse(
        String basketName,
        WorkflowPhase phase,
        String detail,
        Instant lastSuccessAt,
        Instant lastAttemptAt,
        Instant updatedAt,
        Long version
) {
}
