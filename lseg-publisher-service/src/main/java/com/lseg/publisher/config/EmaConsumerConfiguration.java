package com.lseg.publisher.config;

import com.lseg.publisher.lseg.EmaLsegChainReader;
import com.lseg.publisher.lseg.LsegChainReader;
import com.refinitiv.ema.access.EmaFactory;
import com.refinitiv.ema.access.OmmConsumer;
import com.refinitiv.ema.access.OmmConsumerConfig;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.StringUtils;

/**
 * Wires {@link OmmConsumer} and {@link LsegChainReader} when {@code lseg.ema.consumer.enabled=true}.
 */
@Configuration
@ConditionalOnProperty(name = "lseg.ema.consumer.enabled", havingValue = "true")
@EnableConfigurationProperties(EmaConsumerProperties.class)
public class EmaConsumerConfiguration {

    @Bean(destroyMethod = "uninitialize")
    OmmConsumer ommConsumer(EmaConsumerProperties consumer) {
        OmmConsumerConfig cfg;
        if (StringUtils.hasText(consumer.getConfigPath())) {
            cfg = EmaFactory.createOmmConsumerConfig(consumer.getConfigPath());
        } else {
            cfg = EmaFactory.createOmmConsumerConfig();
            if (StringUtils.hasText(consumer.getHost())) {
                cfg.host(consumer.getHost());
            }
            if (StringUtils.hasText(consumer.getUsername())) {
                cfg.username(consumer.getUsername());
            }
            if (StringUtils.hasText(consumer.getPassword())) {
                cfg.password(consumer.getPassword());
            }
            if (StringUtils.hasText(consumer.getPosition())) {
                cfg.position(consumer.getPosition());
            }
            if (StringUtils.hasText(consumer.getApplicationId())) {
                cfg.applicationId(consumer.getApplicationId());
            }
        }
        return EmaFactory.createOmmConsumer(cfg);
    }

    @Bean
    LsegChainReader lsegChainReader(
            OmmConsumer ommConsumer, EmaConsumerProperties consumer, ObjectProvider<MeterRegistry> meterRegistry) {
        return new EmaLsegChainReader(
                ommConsumer, consumer.getServiceName(), consumer.getChainReadTimeout(), meterRegistry.getIfAvailable());
    }
}
