package com.lseg.publisher.lseg;

import com.lseg.publisher.domain.BasketPriceMessage;

/**
 * Abstraction over LSEG Real-Time Distribution System / EMA.
 * Wire the official EMA Java SDK here when the client libraries are available on your artifact repository.
 */
public interface LsegEmaPublisher {

    void publish(BasketPriceMessage message) throws Exception;
}
