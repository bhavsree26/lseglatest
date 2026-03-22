package com.lseg.publisher.config;

import com.lseg.publisher.lseg.EmaNiProviderPublisher;
import com.lseg.publisher.lseg.LsegEmaPublisher;
import com.refinitiv.ema.access.EmaFactory;
import com.refinitiv.ema.access.OmmNiProviderConfig;
import com.refinitiv.ema.access.OmmProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.StringUtils;

/**
 * Wires Refinitiv EMA Non-Interactive Provider when {@code lseg.ema.mode=ema-ni-provider}.
 */
@Configuration
@ConditionalOnProperty(name = "lseg.ema.mode", havingValue = "ema-ni-provider")
@EnableConfigurationProperties(EmaNiProviderProperties.class)
public class EmaNiProviderConfiguration {

    @Bean(destroyMethod = "uninitialize")
    OmmProvider ommNiProvider(EmaNiProviderProperties ni) {
        OmmNiProviderConfig cfg;
        if (StringUtils.hasText(ni.getConfigPath())) {
            cfg = EmaFactory.createOmmNiProviderConfig(ni.getConfigPath());
        } else {
            cfg = EmaFactory.createOmmNiProviderConfig();
            if (StringUtils.hasText(ni.getHost())) {
                cfg.host(ni.getHost());
            }
            if (StringUtils.hasText(ni.getUsername())) {
                cfg.username(ni.getUsername());
            }
            if (StringUtils.hasText(ni.getPassword())) {
                cfg.password(ni.getPassword());
            }
            if (StringUtils.hasText(ni.getPosition())) {
                cfg.position(ni.getPosition());
            }
            if (StringUtils.hasText(ni.getApplicationId())) {
                cfg.applicationId(ni.getApplicationId());
            }
        }
        return EmaFactory.createOmmProvider(cfg);
    }

    @Bean
    LsegEmaPublisher lsegEmaPublisher(
            OmmProvider ommNiProvider,
            EmaNiProviderProperties niProps,
            @Value("${lseg.ema.outbound-publish-enabled:false}") boolean outboundPublishEnabled) {
        return new EmaNiProviderPublisher(ommNiProvider, niProps, outboundPublishEnabled);
    }
}
