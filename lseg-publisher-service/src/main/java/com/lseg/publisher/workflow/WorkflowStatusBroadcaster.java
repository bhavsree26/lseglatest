package com.lseg.publisher.workflow;

/**
 * Publishes workflow status snapshots (e.g. to Solace) after successful persistence.
 */
public interface WorkflowStatusBroadcaster {

    void publish(WorkflowStatusEvent event);
}
