package com.lseg.publisher.workflow;

import com.lseg.publisher.persistence.WorkflowStatusEntity;

import java.util.List;

/**
 * Read path for workflow list API ({@code db} vs {@code cache}).
 */
public interface WorkflowStatusReadPort {

    List<WorkflowStatusEntity> findAll();
}
