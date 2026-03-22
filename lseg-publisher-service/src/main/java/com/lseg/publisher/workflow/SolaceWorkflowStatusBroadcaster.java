package com.lseg.publisher.workflow;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jms.core.JmsTemplate;
import org.springframework.stereotype.Component;

/**
 * Publishes {@link WorkflowStatusEvent} JSON to a Solace topic (pub-sub domain).
 */
@Component
@ConditionalOnProperty(prefix = "lseg.workflow.status", name = "broadcast-enabled", havingValue = "true")
public class SolaceWorkflowStatusBroadcaster implements WorkflowStatusBroadcaster {

    private static final Logger log = LoggerFactory.getLogger(SolaceWorkflowStatusBroadcaster.class);

    private final JmsTemplate workflowStatusTopicJmsTemplate;
    private final ObjectMapper objectMapper;
    private final String topic;

    public SolaceWorkflowStatusBroadcaster(
            @Qualifier("workflowStatusTopicJmsTemplate") JmsTemplate workflowStatusTopicJmsTemplate,
            ObjectMapper objectMapper,
            com.lseg.publisher.config.WorkflowStatusNotificationProperties props) {
        this.workflowStatusTopicJmsTemplate = workflowStatusTopicJmsTemplate;
        this.objectMapper = objectMapper;
        this.topic = props.getTopic();
    }

    @Override
    public void publish(WorkflowStatusEvent event) {
        try {
            String json = objectMapper.writeValueAsString(event);
            workflowStatusTopicJmsTemplate.convertAndSend(topic, json);
        } catch (JsonProcessingException e) {
            log.warn("Workflow status event serialization failed basket={}", event.basketName(), e);
        } catch (Exception e) {
            log.warn("Workflow status topic publish failed basket={}", event.basketName(), e);
        }
    }
}
