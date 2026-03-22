package com.lseg.publisher.workflow;

import com.lseg.publisher.persistence.WorkflowStatusEntity;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory snapshot for {@code read-mode=cache}. Merges by {@code basketName}; ignores stale {@code updatedAt}.
 */
@Component
@ConditionalOnProperty(prefix = "lseg.workflow.status", name = "read-mode", havingValue = "cache")
public class WorkflowStatusSnapshotCache {

    private final ConcurrentHashMap<String, WorkflowStatusEntity> byBasket = new ConcurrentHashMap<>();

    public void replaceAllFromDatabase(List<WorkflowStatusEntity> rows) {
        byBasket.clear();
        for (WorkflowStatusEntity e : rows) {
            byBasket.put(e.getBasketName(), copyOf(e));
        }
    }

    public void mergeEvent(WorkflowStatusEvent event) {
        byBasket.compute(event.basketName(), (k, existing) -> merge(existing, event));
    }

    public List<WorkflowStatusEntity> snapshotSorted() {
        ArrayList<WorkflowStatusEntity> list = new ArrayList<>(byBasket.values());
        list.sort(Comparator.comparing(WorkflowStatusEntity::getBasketName));
        return List.copyOf(list);
    }

    private static WorkflowStatusEntity merge(WorkflowStatusEntity existing, WorkflowStatusEvent event) {
        if (existing != null
                && existing.getUpdatedAt() != null
                && event.updatedAt() != null
                && existing.getUpdatedAt().isAfter(event.updatedAt())) {
            return existing;
        }
        return fromEvent(event);
    }

    static WorkflowStatusEntity fromEvent(WorkflowStatusEvent event) {
        WorkflowStatusEntity e = new WorkflowStatusEntity();
        e.setBasketName(event.basketName());
        e.setPhase(event.phase());
        e.setDetail(event.detail());
        e.setLastSuccessAt(event.lastSuccessAt());
        e.setLastAttemptAt(event.lastAttemptAt());
        e.setUpdatedAt(event.updatedAt());
        e.setVersion(event.version());
        return e;
    }

    private static WorkflowStatusEntity copyOf(WorkflowStatusEntity src) {
        WorkflowStatusEntity e = new WorkflowStatusEntity();
        e.setBasketName(src.getBasketName());
        e.setPhase(src.getPhase());
        e.setDetail(src.getDetail());
        e.setLastSuccessAt(src.getLastSuccessAt());
        e.setLastAttemptAt(src.getLastAttemptAt());
        e.setUpdatedAt(src.getUpdatedAt());
        e.setVersion(src.getVersion());
        return e;
    }

}
