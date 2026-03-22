package com.lseg.publisher.workflow;

/**
 * Applies a workflow snapshot after a successful local DB mutation (read-your-writes for cache mode).
 */
public interface WorkflowStatusLocalProjection {

    void onLocalMutation(WorkflowStatusEvent event);
}
