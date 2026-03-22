package com.lseg.publisher.config;

import com.lseg.publisher.workflow.BroadcastingWorkflowMutationPort;
import com.lseg.publisher.workflow.WorkflowMutationPort;
import com.lseg.publisher.workflow.WorkflowStatusBroadcaster;
import com.lseg.publisher.workflow.WorkflowStatusLocalProjection;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

@Configuration
@EnableConfigurationProperties(WorkflowStatusNotificationProperties.class)
public class WorkflowMutationRegistrationConfiguration {

    @Bean
    @Primary
    WorkflowMutationPort workflowMutationPort(
            @Qualifier("workflowMutationCore") WorkflowMutationPort workflowMutationCore,
            WorkflowStatusBroadcaster workflowStatusBroadcaster,
            WorkflowStatusLocalProjection workflowStatusLocalProjection,
            WorkflowStatusNotificationProperties workflowStatusNotificationProperties) {
        return new BroadcastingWorkflowMutationPort(
                workflowMutationCore,
                workflowStatusBroadcaster,
                workflowStatusLocalProjection,
                workflowStatusNotificationProperties.getEventSource());
    }
}
