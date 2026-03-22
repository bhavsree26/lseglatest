package com.lseg.publisher.workflow;

import com.lseg.publisher.persistence.WorkflowPhase;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class WorkflowStatusSnapshotCacheTest {

    @Test
    void ignoresStaleTopicEventByUpdatedAt() {
        WorkflowStatusSnapshotCache cache = new WorkflowStatusSnapshotCache();
        Instant t1 = Instant.parse("2025-01-01T10:00:00Z");
        Instant t2 = Instant.parse("2025-01-01T11:00:00Z");
        cache.mergeEvent(
                WorkflowStatusEvent.create("B1", WorkflowPhase.PUBLISH_OK, null, t1, t1, t2, 2L, "test"));
        cache.mergeEvent(
                WorkflowStatusEvent.create("B1", WorkflowPhase.PUBLISH_FAILED, "old", null, t1, t1, 1L, "other"));
        assertThat(cache.snapshotSorted()).singleElement().satisfies(e -> {
            assertThat(e.getPhase()).isEqualTo(WorkflowPhase.PUBLISH_OK);
            assertThat(e.getUpdatedAt()).isEqualTo(t2);
        });
    }
}
