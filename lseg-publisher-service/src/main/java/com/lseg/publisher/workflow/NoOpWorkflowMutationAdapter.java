package com.lseg.publisher.workflow;

import java.time.Instant;

/** Skips {@code workflow_status} persistence; see {@code lseg.persistence.workflow-status-write-enabled}. */
public final class NoOpWorkflowMutationAdapter implements WorkflowMutationPort {

    @Override
    public void markPublishingStarted(String basketName, Instant now) {}

    @Override
    public void markPublishSucceeded(String basketName, Instant now) {}

    @Override
    public void markPublishFailed(String basketName, String detail, Instant now) {}

    @Override
    public void markPriceThresholdBreached(String basketName, String detail, Instant now) {}
}
