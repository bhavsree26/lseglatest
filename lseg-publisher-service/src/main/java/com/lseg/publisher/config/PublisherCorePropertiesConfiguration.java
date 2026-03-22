package com.lseg.publisher.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties({PriceThresholdProperties.class, NonProdPublishAllowlistProperties.class})
public class PublisherCorePropertiesConfiguration {
}
