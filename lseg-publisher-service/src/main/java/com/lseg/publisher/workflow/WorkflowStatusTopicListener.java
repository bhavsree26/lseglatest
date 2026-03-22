package com.lseg.publisher.workflow;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jms.annotation.JmsListener;
import org.springframework.stereotype.Component;

/**
 * Subscribes to workflow status topic to refresh the local cache when other instances (or services) publish.
 */
@Component
@ConditionalOnProperty(prefix = "lseg.workflow.status", name = "read-mode", havingValue = "cache")
@ConditionalOnBean(name = "workflowStatusTopicListenerFactory")
public class WorkflowStatusTopicListener {

    private static final Logger log = LoggerFactory.getLogger(WorkflowStatusTopicListener.class);

    private final WorkflowStatusSnapshotCache cache;
    private final ObjectMapper objectMapper;

    public WorkflowStatusTopicListener(WorkflowStatusSnapshotCache cache, ObjectMapper objectMapper) {
        this.cache = cache;
        this.objectMapper = objectMapper;
    }

    @JmsListener(
            destination = "${lseg.workflow.status.topic}",
            containerFactory = "workflowStatusTopicListenerFactory")
    public void onMessage(String json) {
        try {
            WorkflowStatusEvent event = objectMapper.readValue(json, WorkflowStatusEvent.class);
            cache.mergeEvent(event);
        } catch (Exception e) {
            log.warn("Workflow status topic message ignored: {}", e.getMessage());
        }
    }
}
