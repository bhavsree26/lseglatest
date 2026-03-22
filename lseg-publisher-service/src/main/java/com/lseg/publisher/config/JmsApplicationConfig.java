package com.lseg.publisher.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.jms.annotation.EnableJms;

@Configuration
@EnableJms
@ConditionalOnProperty(name = "solace.jms.enabled", havingValue = "true", matchIfMissing = true)
public class JmsApplicationConfig {
}
