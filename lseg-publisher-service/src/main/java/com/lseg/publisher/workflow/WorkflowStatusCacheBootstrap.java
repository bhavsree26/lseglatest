package com.lseg.publisher.workflow;

import com.lseg.publisher.persistence.WorkflowStatusRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Loads {@code workflow_status} into the local snapshot when using {@code read-mode=cache}.
 */
@Component
@ConditionalOnProperty(prefix = "lseg.workflow.status", name = "read-mode", havingValue = "cache")
public class WorkflowStatusCacheBootstrap {

    private final WorkflowStatusRepository repository;
    private final WorkflowStatusSnapshotCache cache;

    public WorkflowStatusCacheBootstrap(WorkflowStatusRepository repository, WorkflowStatusSnapshotCache cache) {
        this.repository = repository;
        this.cache = cache;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void warmCache() {
        cache.replaceAllFromDatabase(repository.findAll());
    }
}
