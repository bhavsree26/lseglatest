package com.lseg.publisher.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Workflow status read path (DB vs local cache) and optional Solace topic broadcast after mutations.
 */
@ConfigurationProperties(prefix = "lseg.workflow.status")
public class WorkflowStatusNotificationProperties {

    public enum ReadMode {
        /** Query {@code workflow_status} on each API list (strong consistency). */
        db,
        /**
         * Serve list from an in-memory snapshot updated on startup, local mutations, and (when Solace is on)
         * topic messages (eventually consistent across instances).
         */
        cache
    }

    private ReadMode readMode = ReadMode.db;

    /** When true, publish a JSON {@link com.lseg.publisher.workflow.WorkflowStatusEvent} to {@link #topic}. */
    private boolean broadcastEnabled = false;

    /** Solace JMS topic for workflow status snapshots (pub-sub). */
    private String topic = "lseg/workflow/status/v1";

    /** Logical source string embedded in events (for downstream routing). */
    private String eventSource = "lseg-publisher-service";

    public ReadMode getReadMode() {
        return readMode;
    }

    public void setReadMode(ReadMode readMode) {
        this.readMode = readMode;
    }

    public boolean isBroadcastEnabled() {
        return broadcastEnabled;
    }

    public void setBroadcastEnabled(boolean broadcastEnabled) {
        this.broadcastEnabled = broadcastEnabled;
    }

    public String getTopic() {
        return topic;
    }

    public void setTopic(String topic) {
        this.topic = topic;
    }

    public String getEventSource() {
        return eventSource;
    }

    public void setEventSource(String eventSource) {
        this.eventSource = eventSource;
    }
}
