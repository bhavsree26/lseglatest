package com.lseg.publisher.actuator;

import com.lseg.publisher.config.EmaConsumerDispatchLifecycle;
import com.refinitiv.ema.access.OmmConsumer;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Minimal readiness signal: EMA consumer dispatch thread is running. Does not perform a live chain read.
 */
@Component("emaConsumer")
@ConditionalOnProperty(name = "lseg.ema.consumer.enabled", havingValue = "true")
public class EmaConsumerHealthIndicator implements HealthIndicator {

    private final OmmConsumer consumer;
    private final EmaConsumerDispatchLifecycle dispatchLifecycle;

    public EmaConsumerHealthIndicator(OmmConsumer consumer, EmaConsumerDispatchLifecycle dispatchLifecycle) {
        this.consumer = consumer;
        this.dispatchLifecycle = dispatchLifecycle;
    }

    @Override
    public Health health() {
        boolean dispatchRunning = dispatchLifecycle.isRunning();
        if (!dispatchRunning) {
            return Health.down()
                    .withDetail("reason", "EMA consumer dispatch thread not running")
                    .withDetail("consumerName", consumer.consumerName())
                    .build();
        }
        return Health.up()
                .withDetail("dispatchRunning", true)
                .withDetail("consumerName", consumer.consumerName())
                .build();
    }
}
