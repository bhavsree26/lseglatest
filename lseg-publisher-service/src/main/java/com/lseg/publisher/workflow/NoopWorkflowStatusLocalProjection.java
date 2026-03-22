package com.lseg.publisher.workflow;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(
        prefix = "lseg.workflow.status",
        name = "read-mode",
        havingValue = "db",
        matchIfMissing = true)
public class NoopWorkflowStatusLocalProjection implements WorkflowStatusLocalProjection {

    @Override
    public void onLocalMutation(WorkflowStatusEvent event) {
        // no-op
    }
}
