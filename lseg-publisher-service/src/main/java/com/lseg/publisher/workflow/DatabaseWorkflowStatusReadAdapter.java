package com.lseg.publisher.workflow;

import com.lseg.publisher.persistence.WorkflowStatusEntity;
import com.lseg.publisher.persistence.WorkflowStatusRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@ConditionalOnProperty(
        prefix = "lseg.workflow.status",
        name = "read-mode",
        havingValue = "db",
        matchIfMissing = true)
public class DatabaseWorkflowStatusReadAdapter implements WorkflowStatusReadPort {

    private final WorkflowStatusRepository repository;

    public DatabaseWorkflowStatusReadAdapter(WorkflowStatusRepository repository) {
        this.repository = repository;
    }

    @Override
    public List<WorkflowStatusEntity> findAll() {
        return repository.findAll();
    }
}
