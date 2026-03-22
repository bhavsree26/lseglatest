package com.lseg.publisher.config;

import jakarta.jms.ConnectionFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jms.core.JmsTemplate;

@Configuration
@ConditionalOnProperty(name = "solace.jms.enabled", havingValue = "true", matchIfMissing = true)
public class SolaceJmsTemplateConfiguration {

    @Bean
    JmsTemplate jmsTemplate(
            ConnectionFactory connectionFactory,
            @Value("${solace.jms.basket-consumer-pub-sub:false}") boolean basketIngressPubSub) {
        JmsTemplate t = new JmsTemplate(connectionFactory);
        t.setPubSubDomain(basketIngressPubSub);
        return t;
    }
}
