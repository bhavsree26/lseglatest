package com.lseg.publisher.workflow;

import com.lseg.publisher.persistence.WorkflowPhase;

import java.time.Instant;

/**
 * Hot-path workflow persistence via JDBC upserts (lower latency, less GC vs ORM load/save).
 */
public interface WorkflowMutationPort {

    void markPublishingStarted(String basketName, Instant now);

    void markPublishSucceeded(String basketName, Instant now);

    void markPublishFailed(String basketName, String detail, Instant now);

    void markPriceThresholdBreached(String basketName, String detail, Instant now);
}
