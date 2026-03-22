package com.lseg.publisher.workflow;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(prefix = "lseg.workflow.status", name = "broadcast-enabled", havingValue = "false", matchIfMissing = true)
public class NoopWorkflowStatusBroadcaster implements WorkflowStatusBroadcaster {

    @Override
    public void publish(WorkflowStatusEvent event) {
        // no-op
    }
}
