package com.lseg.publisher.workflow;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConditionalOnProperty(
        prefix = "lseg.persistence",
        name = "workflow-status-write-enabled",
        havingValue = "false")
public class NoOpWorkflowMutationConfiguration {

    @Bean("workflowMutationCore")
    WorkflowMutationPort noOpWorkflowMutationCore() {
        return new NoOpWorkflowMutationAdapter();
    }
}
