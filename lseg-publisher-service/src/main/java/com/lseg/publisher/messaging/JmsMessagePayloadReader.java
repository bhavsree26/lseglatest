package com.lseg.publisher.messaging;

import jakarta.jms.BytesMessage;
import jakarta.jms.JMSException;
import jakarta.jms.Message;
import jakarta.jms.TextMessage;

import java.nio.charset.StandardCharsets;

/**
 * Extracts JSON text from JMS messages; prefers JMS 2.0 {@link Message#getBody(Class)} when available.
 */
public final class JmsMessagePayloadReader {

    private JmsMessagePayloadReader() {
    }

    public static String readJsonUtf8(Message message) throws JMSException {
        if (message instanceof TextMessage textMessage) {
            return textMessage.getText();
        }
        if (message instanceof BytesMessage bm) {
            try {
                byte[] bytes = message.getBody(byte[].class);
                if (bytes != null) {
                    return new String(bytes, StandardCharsets.UTF_8);
                }
            } catch (Exception ex) {
                // Some JMS 1.1 providers do not implement Message#getBody(byte[].class).
                return readBytesMessageLegacy(bm);
            }
            return readBytesMessageLegacy(bm);
        }
        throw new IllegalArgumentException("Unsupported JMS message type: " + message.getClass().getName());
    }

    private static String readBytesMessageLegacy(BytesMessage bm) throws JMSException {
        long len = bm.getBodyLength();
        if (len < 0 || len > Integer.MAX_VALUE - 8) {
            throw new JMSException("Invalid BytesMessage body length: " + len);
        }
        byte[] data = new byte[(int) len];
        bm.readBytes(data);
        return new String(data, StandardCharsets.UTF_8);
    }
}
