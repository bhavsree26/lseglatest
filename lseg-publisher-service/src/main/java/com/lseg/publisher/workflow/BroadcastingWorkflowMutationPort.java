package com.lseg.publisher.workflow;

import com.lseg.publisher.persistence.WorkflowPhase;

import java.time.Instant;

/**
 * Delegates persistence then updates optional local cache and publishes to Solace.
 */
public final class BroadcastingWorkflowMutationPort implements WorkflowMutationPort {

    private final WorkflowMutationPort delegate;
    private final WorkflowStatusBroadcaster broadcaster;
    private final WorkflowStatusLocalProjection localProjection;
    private final String eventSource;

    public BroadcastingWorkflowMutationPort(
            WorkflowMutationPort delegate,
            WorkflowStatusBroadcaster broadcaster,
            WorkflowStatusLocalProjection localProjection,
            String eventSource) {
        this.delegate = delegate;
        this.broadcaster = broadcaster;
        this.localProjection = localProjection;
        this.eventSource = eventSource;
    }

    @Override
    public void markPublishingStarted(String basketName, Instant now) {
        delegate.markPublishingStarted(basketName, now);
        WorkflowStatusEvent event = WorkflowStatusEvent.create(
                basketName,
                WorkflowPhase.PUBLISHING_TO_LSEG,
                WorkflowMessages.PUBLISHING_DETAIL,
                null,
                now,
                now,
                null,
                eventSource);
        localProjection.onLocalMutation(event);
        broadcaster.publish(event);
    }

    @Override
    public void markPublishSucceeded(String basketName, Instant now) {
        delegate.markPublishSucceeded(basketName, now);
        WorkflowStatusEvent event = WorkflowStatusEvent.create(
                basketName, WorkflowPhase.PUBLISH_OK, null, now, now, now, null, eventSource);
        localProjection.onLocalMutation(event);
        broadcaster.publish(event);
    }

    @Override
    public void markPublishFailed(String basketName, String detail, Instant now) {
        delegate.markPublishFailed(basketName, detail, now);
        WorkflowStatusEvent event = WorkflowStatusEvent.create(
                basketName,
                WorkflowPhase.PUBLISH_FAILED,
                detail,
                null,
                now,
                now,
                null,
                eventSource);
        localProjection.onLocalMutation(event);
        broadcaster.publish(event);
    }

    @Override
    public void markPriceThresholdBreached(String basketName, String detail, Instant now) {
        delegate.markPriceThresholdBreached(basketName, detail, now);
        WorkflowStatusEvent event = WorkflowStatusEvent.create(
                basketName,
                WorkflowPhase.PRICE_THRESHOLD_BREACHED,
                detail,
                null,
                now,
                now,
                null,
                eventSource);
        localProjection.onLocalMutation(event);
        broadcaster.publish(event);
    }
}
