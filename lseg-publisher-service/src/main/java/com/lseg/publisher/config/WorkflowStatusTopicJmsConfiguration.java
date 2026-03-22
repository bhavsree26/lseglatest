package com.lseg.publisher.config;

import jakarta.jms.ConnectionFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jms.config.DefaultJmsListenerContainerFactory;
import org.springframework.jms.config.JmsListenerContainerFactory;
import org.springframework.jms.core.JmsTemplate;

/**
 * Pub-sub {@link JmsTemplate} and listener factory for workflow status topic (separate from queue ingress).
 */
@Configuration
@ConditionalOnProperty(name = "solace.jms.enabled", havingValue = "true", matchIfMissing = true)
public class WorkflowStatusTopicJmsConfiguration {

    @Bean
    @ConditionalOnProperty(prefix = "lseg.workflow.status", name = "broadcast-enabled", havingValue = "true")
    @Qualifier("workflowStatusTopicJmsTemplate")
    JmsTemplate workflowStatusTopicJmsTemplate(ConnectionFactory connectionFactory) {
        JmsTemplate t = new JmsTemplate(connectionFactory);
        t.setPubSubDomain(true);
        return t;
    }

    @Bean
    @ConditionalOnProperty(
            prefix = "lseg.workflow.status",
            name = "read-mode",
            havingValue = "cache")
    @Qualifier("workflowStatusTopicListenerFactory")
    JmsListenerContainerFactory<?> workflowStatusTopicListenerFactory(ConnectionFactory connectionFactory) {
        DefaultJmsListenerContainerFactory f = new DefaultJmsListenerContainerFactory();
        f.setConnectionFactory(connectionFactory);
        f.setPubSubDomain(true);
        f.setSessionTransacted(false);
        f.setAutoStartup(true);
        return f;
    }
}
