package com.lseg.publisher.messaging;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.protobuf.InvalidProtocolBufferException;
import com.lseg.publisher.config.BasketPayloadProperties;
import com.lseg.publisher.config.BasketPayloadProperties.BasketPayloadFormat;
import com.lseg.publisher.domain.BasketPriceMessage;
import com.lseg.publisher.exception.BasketIngestException;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.jms.JMSException;
import jakarta.jms.Message;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jms.annotation.JmsListener;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "solace.jms.enabled", havingValue = "true", matchIfMissing = true)
public class SolaceBasketPriceListener {

    private static final Logger log = LoggerFactory.getLogger(SolaceBasketPriceListener.class);

    private final ObjectMapper objectMapper;
    private final BasketSequenceDispatcher dispatcher;
    private final BasketPayloadProperties payloadProperties;
    private final Counter received;

    public SolaceBasketPriceListener(
            ObjectMapper objectMapper,
            BasketSequenceDispatcher dispatcher,
            BasketPayloadProperties payloadProperties,
            MeterRegistry meterRegistry) {
        this.objectMapper = objectMapper;
        this.dispatcher = dispatcher;
        this.payloadProperties = payloadProperties;
        this.received = meterRegistry.counter("solace.basket.messages.received");
    }

    @JmsListener(
            destination = "${solace.jms.queue}",
            concurrency = "${solace.jms.listener.concurrency:4}",
            containerFactory = "basketPriceIngressListenerFactory")
    public void onMessage(Message message) {
        try {
            BasketPriceMessage parsed = parsePayload(message);
            dispatcher.enqueue(parsed);
            received.increment();
        } catch (JsonProcessingException e) {
            log.error("Invalid basket JSON from Solace", e);
            throw new BasketIngestException("Invalid basket JSON", e);
        } catch (InvalidProtocolBufferException e) {
            log.error("Invalid basket protobuf from Solace", e);
            throw new BasketIngestException("Invalid basket protobuf", e);
        } catch (JMSException e) {
            log.error("JMS failure reading Solace message", e);
            throw new BasketIngestException("JMS failure reading message", e);
        }
    }

    private BasketPriceMessage parsePayload(Message message) throws JMSException, JsonProcessingException, InvalidProtocolBufferException {
        BasketPayloadFormat format = resolveFormat(message);
        if (format == BasketPayloadFormat.protobuf) {
            byte[] bytes = JmsMessageBinaryPayloadReader.readBytes(message);
            return BasketPriceProtobufMapper.toDomain(bytes);
        }
        String body = JmsMessagePayloadReader.readJsonUtf8(message);
        return objectMapper.readValue(body, BasketPriceMessage.class);
    }

    private BasketPayloadFormat resolveFormat(Message message) throws JMSException {
        return switch (payloadProperties.getBasketPayloadFormat()) {
            case json -> BasketPayloadFormat.json;
            case protobuf -> BasketPayloadFormat.protobuf;
            case auto -> resolveAutoFormat(message);
        };
    }

    private BasketPayloadFormat resolveAutoFormat(Message message) throws JMSException {
        String v = message.getStringProperty(BasketPayloadProperties.JMS_PROPERTY_FORMAT);
        if (v == null) {
            return payloadProperties.getAutoFallback();
        }
        if ("protobuf".equalsIgnoreCase(v.trim())) {
            return BasketPayloadFormat.protobuf;
        }
        return BasketPayloadFormat.json;
    }
}
