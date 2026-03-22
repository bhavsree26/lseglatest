package com.lseg.publisher.messaging;

import jakarta.jms.BytesMessage;
import jakarta.jms.JMSException;
import jakarta.jms.Message;

/**
 * Reads raw bytes from a JMS {@link BytesMessage} (for protobuf ingress).
 */
public final class JmsMessageBinaryPayloadReader {

    private JmsMessageBinaryPayloadReader() {}

    public static byte[] readBytes(Message message) throws JMSException {
        if (!(message instanceof BytesMessage bm)) {
            throw new IllegalArgumentException(
                    "Protobuf payload requires JMS BytesMessage, got: " + message.getClass().getName());
        }
        long len = bm.getBodyLength();
        if (len < 0 || len > Integer.MAX_VALUE - 8) {
            throw new JMSException("Invalid BytesMessage body length: " + len);
        }
        byte[] data = new byte[(int) len];
        bm.readBytes(data);
        return data;
    }
}
