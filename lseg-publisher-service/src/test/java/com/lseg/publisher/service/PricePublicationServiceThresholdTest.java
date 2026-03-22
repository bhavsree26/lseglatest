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

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class PricePublicationServiceThresholdTest {

    @Mock
    private LsegEmaPublisher lsegEmaPublisher;

    @Mock
    private WorkflowStatusService workflowStatusService;

    @Mock
    private NonProdLsegPublishGate nonProdLsegPublishGate;

    private PriceThresholdProperties props;
    private PricePublicationService service;

    @BeforeEach
    void setUp() {
        org.mockito.Mockito.lenient()
                .when(nonProdLsegPublishGate.isPublishPermitted(org.mockito.ArgumentMatchers.anyString()))
                .thenReturn(true);
        props = new PriceThresholdProperties();
        props.setEnabled(true);
        props.setMaxRelativeChangePercent(new BigDecimal("1.0"));
        props.setOnBreach(PriceThresholdProperties.OnBreach.BLOCK);
        props.setBasis(PriceThresholdProperties.Basis.LAST);
        service = new PricePublicationService(
                lsegEmaPublisher,
                workflowStatusService,
                new PublicationMetrics(new SimpleMeterRegistry(), false),
                props,
                nonProdLsegPublishGate);
    }

    @Test
    void firstPublishNoPrevious_skipsThreshold() throws Exception {
        var m = msg("B1", "100");
        service.publishInOrder(m);
        verify(lsegEmaPublisher).publish(m);
        verify(workflowStatusService).markPublishingStart("B1");
        verify(workflowStatusService).markSuccess("B1");
    }

    @Test
    void withinThreshold_publishes() throws Exception {
        service.publishInOrder(msg("B2", "100"));
        service.publishInOrder(msg("B2", "100.5"));
        verify(lsegEmaPublisher, org.mockito.Mockito.times(2)).publish(any());
    }

    @Test
    void blockMode_exceedsThreshold_skipsLsegAndMarksWorkflow() throws Exception {
        service.publishInOrder(msg("B3", "100"));
        service.publishInOrder(msg("B3", "110"));
        verify(lsegEmaPublisher, times(1)).publish(any());
        verify(workflowStatusService).markPriceThresholdBreached(eq("B3"), org.mockito.ArgumentMatchers.contains("Price change"));
    }

    @Test
    void warnMode_stillPublishes() throws Exception {
        props.setOnBreach(PriceThresholdProperties.OnBreach.WARN);
        service = new PricePublicationService(
                lsegEmaPublisher,
                workflowStatusService,
                new PublicationMetrics(new SimpleMeterRegistry(), false),
                props,
                nonProdLsegPublishGate);
        service.publishInOrder(msg("B4", "100"));
        service.publishInOrder(msg("B4", "200"));
        verify(lsegEmaPublisher, org.mockito.Mockito.times(2)).publish(any());
        verify(workflowStatusService, never()).markPriceThresholdBreached(any(), any());
    }

    private static BasketPriceMessage msg(String basket, String last) {
        BigDecimal p = new BigDecimal(last);
        return new BasketPriceMessage(basket, p, p, p, "USD", Instant.parse("2025-01-01T00:00:00Z"));
    }
}
