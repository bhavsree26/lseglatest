package com.lseg.publisher.service;

import com.lseg.publisher.persistence.WorkflowStatusEntity;
import com.lseg.publisher.workflow.WorkflowMutationPort;
import com.lseg.publisher.workflow.WorkflowStatusReadPort;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

/**
 * Read model via {@link WorkflowStatusReadPort} ({@code db} or {@code cache}); writes use {@link WorkflowMutationPort}.
 */
@Service
public class WorkflowStatusService {

    private final WorkflowStatusReadPort workflowStatusReadPort;
    private final WorkflowMutationPort workflowMutations;

    public WorkflowStatusService(WorkflowStatusReadPort workflowStatusReadPort, WorkflowMutationPort workflowMutations) {
        this.workflowStatusReadPort = workflowStatusReadPort;
        this.workflowMutations = workflowMutations;
    }

    public List<WorkflowStatusEntity> findAll() {
        return workflowStatusReadPort.findAll();
    }

    public void markPublishingStart(String basketName) {
        Instant now = Instant.now();
        workflowMutations.markPublishingStarted(basketName, now);
    }

    public void markSuccess(String basketName) {
        Instant now = Instant.now();
        workflowMutations.markPublishSucceeded(basketName, now);
    }

    public void markFailure(String basketName, String reason) {
        Instant now = Instant.now();
        workflowMutations.markPublishFailed(basketName, reason, now);
    }

    public void markPriceThresholdBreached(String basketName, String detail) {
        Instant now = Instant.now();
        workflowMutations.markPriceThresholdBreached(basketName, detail, now);
    }
}
