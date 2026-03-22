package com.lseg.publisher.messaging;

import com.google.protobuf.InvalidProtocolBufferException;
import com.lseg.publisher.domain.BasketPriceMessage;
import com.lseg.publisher.proto.BasketPrice;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Maps protobuf {@link BasketPrice} to domain {@link BasketPriceMessage}.
 */
public final class BasketPriceProtobufMapper {

    private BasketPriceProtobufMapper() {}

    public static BasketPriceMessage toDomain(byte[] protobufBytes) throws InvalidProtocolBufferException {
        BasketPrice pb = BasketPrice.parseFrom(protobufBytes);
        return new BasketPriceMessage(
                pb.getBasketName(),
                new BigDecimal(pb.getBidPrice()),
                new BigDecimal(pb.getAskPrice()),
                new BigDecimal(pb.getLastPrice()),
                pb.getCurrency(),
                Instant.ofEpochMilli(pb.getPublishTimeEpochMs()));
    }
}
