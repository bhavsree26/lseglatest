package com.lseg.publisher.service;

import com.lseg.publisher.config.PriceThresholdProperties;
import com.lseg.publisher.domain.BasketPriceMessage;
import com.lseg.publisher.lseg.LsegEmaPublisher;
import com.lseg.publisher.lseg.PublicationMetrics;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PricePublicationServiceAllowlistTest {

    @Mock
    private LsegEmaPublisher lsegEmaPublisher;

    @Mock
    private WorkflowStatusService workflowStatusService;

    @Mock
    private NonProdLsegPublishGate nonProdLsegPublishGate;

    private PricePublicationService service;

    @BeforeEach
    void setUp() {
        PriceThresholdProperties props = new PriceThresholdProperties();
        props.setEnabled(false);
        service = new PricePublicationService(
                lsegEmaPublisher,
                workflowStatusService,
                new PublicationMetrics(new SimpleMeterRegistry(), false),
                props,
                nonProdLsegPublishGate);
    }

    @Test
    void whenGateDenies_skipsEmaAndMarksFailure() throws Exception {
        when(nonProdLsegPublishGate.isPublishPermitted("X")).thenReturn(false);
        when(nonProdLsegPublishGate.detailForSkip()).thenReturn("detail");
        var m = new BasketPriceMessage(
                "X", bd("1"), bd("2"), bd("1.5"), "USD", Instant.parse("2025-01-01T00:00:00Z"));
        service.publishInOrder(m);
        verify(lsegEmaPublisher, never()).publish(org.mockito.ArgumentMatchers.any());
        verify(workflowStatusService, never()).markPublishingStart(org.mockito.ArgumentMatchers.any());
        verify(workflowStatusService).markFailure(eq("X"), eq("detail"));
    }

    @Test
    void whenGateAllows_publishes() throws Exception {
        when(nonProdLsegPublishGate.isPublishPermitted("Y")).thenReturn(true);
        var m = new BasketPriceMessage(
                "Y", bd("1"), bd("2"), bd("1.5"), "USD", Instant.parse("2025-01-01T00:00:00Z"));
        service.publishInOrder(m);
        verify(lsegEmaPublisher).publish(m);
        verify(workflowStatusService).markSuccess("Y");
    }

    private static BigDecimal bd(String v) {
        return new BigDecimal(v);
    }
}
