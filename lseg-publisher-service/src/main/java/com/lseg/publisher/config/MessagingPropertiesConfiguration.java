package com.lseg.publisher.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(BasketPayloadProperties.class)
public class MessagingPropertiesConfiguration {}
