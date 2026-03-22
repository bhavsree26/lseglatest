package com.lseg.publisher.lseg;

import com.lseg.publisher.config.EmaNiProviderProperties;
import com.lseg.publisher.domain.BasketPriceMessage;
import com.refinitiv.ema.access.EmaFactory;
import com.refinitiv.ema.access.FieldList;
import com.refinitiv.ema.access.OmmProvider;
import com.refinitiv.ema.access.OmmState;
import com.refinitiv.ema.access.RefreshMsg;
import com.refinitiv.ema.access.UpdateMsg;
import com.refinitiv.ema.rdm.EmaRdm;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Publishes {@link BasketPriceMessage} as RDM Market Price via Refinitiv EMA Non-Interactive Provider.
 * First message per basket sends a {@link RefreshMsg}; later messages send {@link UpdateMsg}.
 * <p>
 * Field IDs follow standard Market Price RDM (see EMA Java RDM Usage Guide). Confirm FIDs with your
 * infrastructure dictionary if your ADS uses custom fields.
 */
public final class EmaNiProviderPublisher implements LsegEmaPublisher {

    private static final Logger log = LoggerFactory.getLogger(EmaNiProviderPublisher.class);

    /** DSPLY_NAME */
    private static final int FID_DSPLY_NAME = 3;
    /** CURRENCY */
    private static final int FID_CURRENCY = 15;
    /** TRDPRC_1 — last / trade price */
    private static final int FID_TRDPRC_1 = 6;
    /** BID */
    private static final int FID_BID = 22;
    /** ASK */
    private static final int FID_ASK = 25;

    private final OmmProvider provider;
    private final EmaNiProviderProperties niProps;
    private final boolean outboundPublishEnabled;
    private final AtomicLong nextHandle = new AtomicLong(1);
    private final ConcurrentHashMap<String, Long> basketToHandle = new ConcurrentHashMap<>();
    private final Set<String> initialRefreshSent = ConcurrentHashMap.newKeySet();

    public EmaNiProviderPublisher(
            OmmProvider provider,
            EmaNiProviderProperties niProps,
            boolean outboundPublishEnabled) {
        this.provider = provider;
        this.niProps = niProps;
        this.outboundPublishEnabled = outboundPublishEnabled;
    }

    @Override
    public void publish(BasketPriceMessage message) throws Exception {
        if (!outboundPublishEnabled) {
            return;
        }
        String ric = niProps.resolveItemName(message.basketName());
        long handle = basketToHandle.computeIfAbsent(message.basketName(), k -> nextHandle.getAndIncrement());
        String service = niProps.getServiceName();

        if (initialRefreshSent.add(message.basketName())) {
            FieldList fieldList = buildFieldList(message, true);
            RefreshMsg refresh = EmaFactory.createRefreshMsg()
                    .serviceName(service)
                    .name(ric)
                    .domainType(EmaRdm.MMT_MARKET_PRICE)
                    .state(
                            OmmState.StreamState.OPEN,
                            OmmState.DataState.OK,
                            OmmState.StatusCode.NONE,
                            "UnSolicited refresh")
                    .payload(fieldList)
                    .complete(true);
            provider.submit(refresh, handle);
            log.debug("EMA NI refresh submitted ric={} handle={}", ric, handle);
        } else {
            FieldList fieldList = buildFieldList(message, false);
            UpdateMsg update = EmaFactory.createUpdateMsg()
                    .serviceName(service)
                    .name(ric)
                    .domainType(EmaRdm.MMT_MARKET_PRICE)
                    .payload(fieldList);
            provider.submit(update, handle);
            log.debug("EMA NI update submitted ric={} handle={}", ric, handle);
        }
    }

    private static FieldList buildFieldList(BasketPriceMessage message, boolean includeDisplayName) {
        FieldList fieldList = EmaFactory.createFieldList();
        if (includeDisplayName) {
            String display = message.basketName();
            if (display.length() > 16) {
                display = display.substring(0, 16);
            }
            fieldList.add(EmaFactory.createFieldEntry().ascii(FID_DSPLY_NAME, display));
            fieldList.add(EmaFactory.createFieldEntry().ascii(FID_CURRENCY, message.currency()));
        }
        fieldList.add(EmaFactory.createFieldEntry().realFromDouble(FID_BID, message.bidPrice().doubleValue()));
        fieldList.add(EmaFactory.createFieldEntry().realFromDouble(FID_ASK, message.askPrice().doubleValue()));
        fieldList.add(EmaFactory.createFieldEntry().realFromDouble(FID_TRDPRC_1, message.lastPrice().doubleValue()));
        return fieldList;
    }
}
