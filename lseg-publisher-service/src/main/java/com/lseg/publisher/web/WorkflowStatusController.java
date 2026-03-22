package com.lseg.publisher.web;

import com.lseg.publisher.persistence.WorkflowStatusEntity;
import com.lseg.publisher.service.WorkflowStatusService;
import com.lseg.publisher.web.dto.WorkflowStatusResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/workflow-status")
public class WorkflowStatusController {

    private final WorkflowStatusService workflowStatusService;

    public WorkflowStatusController(WorkflowStatusService workflowStatusService) {
        this.workflowStatusService = workflowStatusService;
    }

    @GetMapping
    public List<WorkflowStatusResponse> list() {
        return workflowStatusService.findAll().stream().map(this::toDto).toList();
    }

    private WorkflowStatusResponse toDto(WorkflowStatusEntity e) {
        return new WorkflowStatusResponse(
                e.getBasketName(),
                e.getPhase(),
                e.getDetail(),
                e.getLastSuccessAt(),
                e.getLastAttemptAt(),
                e.getUpdatedAt(),
                e.getVersion());
    }
}
