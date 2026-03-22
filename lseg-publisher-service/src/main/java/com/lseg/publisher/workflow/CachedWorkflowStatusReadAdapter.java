package com.lseg.publisher.workflow;

import com.lseg.publisher.persistence.WorkflowStatusEntity;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@ConditionalOnProperty(prefix = "lseg.workflow.status", name = "read-mode", havingValue = "cache")
public class CachedWorkflowStatusReadAdapter implements WorkflowStatusReadPort {

    private final WorkflowStatusSnapshotCache cache;

    public CachedWorkflowStatusReadAdapter(WorkflowStatusSnapshotCache cache) {
        this.cache = cache;
    }

    @Override
    public List<WorkflowStatusEntity> findAll() {
        return cache.snapshotSorted();
    }
}
