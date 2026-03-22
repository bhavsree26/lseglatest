package com.lseg.publisher.persistence;

public enum WorkflowPhase {
    IDLE,
    PUBLISHING_TO_LSEG,
    PUBLISH_OK,
    PUBLISH_FAILED,
    /** Publish skipped: relative price move vs last successful publish exceeded configured threshold. */
    PRICE_THRESHOLD_BREACHED
}
