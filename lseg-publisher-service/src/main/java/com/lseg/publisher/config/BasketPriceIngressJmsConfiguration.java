package com.lseg.publisher.config;

import jakarta.jms.ConnectionFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jms.config.DefaultJmsListenerContainerFactory;
import org.springframework.jms.config.JmsListenerContainerFactory;

/**
 * Basket price ingress uses {@code solace.jms.queue} as either a queue (point-to-point) or a JMS topic
 * (pub-sub), controlled by {@code solace.jms.basket-consumer-pub-sub}. Must match {@link SolaceJmsTemplateConfiguration}
 * so producers and the {@link com.lseg.publisher.messaging.SolaceBasketPriceListener} agree.
 */
@Configuration
@ConditionalOnProperty(name = "solace.jms.enabled", havingValue = "true", matchIfMissing = true)
public class BasketPriceIngressJmsConfiguration {

    @Bean
    JmsListenerContainerFactory<?> basketPriceIngressListenerFactory(
            ConnectionFactory connectionFactory,
            @Value("${solace.jms.basket-consumer-pub-sub:false}") boolean pubSubDomain) {
        DefaultJmsListenerContainerFactory factory = new DefaultJmsListenerContainerFactory();
        factory.setConnectionFactory(connectionFactory);
        factory.setPubSubDomain(pubSubDomain);
        factory.setSessionTransacted(false);
        factory.setAutoStartup(true);
        return factory;
    }
}
