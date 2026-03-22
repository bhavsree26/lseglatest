package com.lseg.publisher.workflow;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(prefix = "lseg.workflow.status", name = "read-mode", havingValue = "cache")
public class CachingWorkflowStatusLocalProjection implements WorkflowStatusLocalProjection {

    private final WorkflowStatusSnapshotCache cache;

    public CachingWorkflowStatusLocalProjection(WorkflowStatusSnapshotCache cache) {
        this.cache = cache;
    }

    @Override
    public void onLocalMutation(WorkflowStatusEvent event) {
        cache.mergeEvent(event);
    }
}
