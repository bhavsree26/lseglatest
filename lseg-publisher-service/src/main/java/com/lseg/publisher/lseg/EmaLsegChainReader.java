package com.lseg.publisher.lseg;

import com.refinitiv.ema.access.AckMsg;
import com.refinitiv.ema.access.DataType;
import com.refinitiv.ema.access.EmaFactory;
import com.refinitiv.ema.access.FieldEntry;
import com.refinitiv.ema.access.FieldList;
import com.refinitiv.ema.access.GenericMsg;
import com.refinitiv.ema.access.Msg;
import com.refinitiv.ema.access.OmmConsumer;
import com.refinitiv.ema.access.OmmConsumerClient;
import com.refinitiv.ema.access.OmmConsumerEvent;
import com.refinitiv.ema.access.OmmState;
import com.refinitiv.ema.access.ReqMsg;
import com.refinitiv.ema.access.RefreshMsg;
import com.refinitiv.ema.access.StatusMsg;
import com.refinitiv.ema.access.UpdateMsg;
import com.refinitiv.ema.rdm.EmaRdm;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.lang.Nullable;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

/**
 * {@link LsegChainReader} backed by {@link OmmConsumer}. Requires a running consumer dispatch thread
 * ({@link com.lseg.publisher.config.EmaConsumerDispatchLifecycle}).
 *
 * <p>Production checklist (not exhaustive):
 *
 * <ul>
 *   <li>Validate against real RTDS: service name, chain RICs, FIDs, {@code LONG_LINK1} encoding (dictionary).</li>
 *   <li>Run integration or smoke chain reads in lower env; unit tests do not substitute for feed behavior.</li>
 *   <li>Ensure dispatch lifecycle has started before calling read APIs (after Spring {@code ContextRefreshed}).</li>
 *   <li>Monitor Micrometer {@code lseg.chain.read} (timer by {@code outcome}) and {@code lseg.chain.pages}.</li>
 *   <li>Use Actuator {@code /actuator/health/emaConsumer} for dispatch-up signal; it does not execute a chain read.</li>
 *   <li>Store host/username/password in secrets; use {@code config-path} or env-specific YAML only in secure channels.</li>
 *   <li>Throughput: reads hold a global lock; high concurrency may need queuing or multiple consumers.</li>
 * </ul>
 */
public final class EmaLsegChainReader implements LsegChainReader {

    private static final Logger log = LoggerFactory.getLogger(EmaLsegChainReader.class);

    private final OmmConsumer consumer;
    private final String serviceName;
    private final Duration defaultTimeout;
    private final Object chainReadLock = new Object();

    @Nullable
    private final Timer successTimer;

    @Nullable
    private final Timer failureTimer;

    @Nullable
    private final Counter pagesCounter;

    @Nullable
    private final MeterRegistry meterRegistry;

    public EmaLsegChainReader(
            OmmConsumer consumer, String serviceName, Duration defaultTimeout, @Nullable MeterRegistry meterRegistry) {
        this.consumer = consumer;
        this.serviceName = serviceName;
        this.defaultTimeout = defaultTimeout;
        this.meterRegistry = meterRegistry;
        if (meterRegistry != null) {
            this.successTimer = Timer.builder("lseg.chain.read")
                    .description("Wall time for full chain resolution (all NEXT_LR pages)")
                    .tag("outcome", "success")
                    .register(meterRegistry);
            this.failureTimer = Timer.builder("lseg.chain.read")
                    .description("Wall time for full chain resolution (all NEXT_LR pages)")
                    .tag("outcome", "failure")
                    .register(meterRegistry);
            this.pagesCounter = Counter.builder("lseg.chain.pages")
                    .description("Chain pages fetched (one per successful registerClient page)")
                    .register(meterRegistry);
        } else {
            this.successTimer = null;
            this.failureTimer = null;
            this.pagesCounter = null;
        }
    }

    @Override
    public List<String> readConstituentRics(String chainRic) {
        return readConstituentRics(chainRic, defaultTimeout);
    }

    @Override
    public List<String> readConstituentRics(String chainRic, Duration timeout) {
        if (!StringUtils.hasText(chainRic)) {
            throw new IllegalArgumentException("chainRic must not be blank");
        }
        if (timeout == null || timeout.isNegative() || timeout.isZero()) {
            throw new IllegalArgumentException("timeout must be positive");
        }
        synchronized (chainReadLock) {
            if (successTimer != null && failureTimer != null && meterRegistry != null) {
                Timer.Sample sample = Timer.start(meterRegistry);
                try {
                    List<String> result = resolveChainInternal(chainRic.trim(), timeout);
                    sample.stop(successTimer);
                    return result;
                } catch (RuntimeException e) {
                    sample.stop(failureTimer);
                    throw e;
                }
            }
            return resolveChainInternal(chainRic.trim(), timeout);
        }
    }

    private List<String> resolveChainInternal(String chainRic, Duration timeout) {
        Instant deadline = Instant.now().plus(timeout);
        List<String> all = new ArrayList<>();
        String current = chainRic;
        while (current != null) {
            Duration remaining = Duration.between(Instant.now(), deadline);
            if (remaining.isNegative() || remaining.isZero()) {
                throw new ChainReadException("Timeout resolving chain; last RIC=" + current);
            }
            ChainPage page = fetchOnePage(current, remaining);
            if (pagesCounter != null) {
                pagesCounter.increment();
            }
            all.addAll(page.constituents());
            current = emptyToNull(page.nextChainRicOrNull());
        }
        return List.copyOf(all);
    }

    private ChainPage fetchOnePage(String chainRic, Duration timeout) {
        CountDownLatch latch = new CountDownLatch(1);
        AtomicReference<ChainPage> pageRef = new AtomicReference<>();
        AtomicReference<String> failure = new AtomicReference<>();
        PageAccumulator acc = new PageAccumulator();

        OmmConsumerClient client = new OmmConsumerClient() {
            @Override
            public void onRefreshMsg(RefreshMsg msg, OmmConsumerEvent event) {
                try {
                    mergeAccumulator(acc, msg);
                    if (msg.complete()) {
                        pageRef.set(acc.toChainPage());
                        latch.countDown();
                    }
                } catch (RuntimeException e) {
                    failure.set(e.getMessage());
                    latch.countDown();
                }
            }

            @Override
            public void onUpdateMsg(UpdateMsg msg, OmmConsumerEvent event) {
                try {
                    mergeAccumulator(acc, msg);
                } catch (RuntimeException e) {
                    failure.set(e.getMessage());
                    latch.countDown();
                }
            }

            @Override
            public void onStatusMsg(StatusMsg msg, OmmConsumerEvent event) {
                if (msg.hasState()) {
                    int ss = msg.state().streamState();
                    if (ss == OmmState.StreamState.CLOSED
                            || ss == OmmState.StreamState.CLOSED_RECOVER
                            || ss == OmmState.StreamState.CLOSED_REDIRECTED) {
                        failure.set("Stream closed: " + msg.state());
                        latch.countDown();
                    }
                }
            }

            @Override
            public void onGenericMsg(GenericMsg msg, OmmConsumerEvent event) {
                // no-op
            }

            @Override
            public void onAckMsg(AckMsg msg, OmmConsumerEvent event) {
                // no-op
            }

            @Override
            public void onAllMsg(Msg msg, OmmConsumerEvent event) {
                // no-op
            }
        };

        ReqMsg req = EmaFactory.createReqMsg()
                .serviceName(serviceName)
                .name(chainRic)
                .domainType(EmaRdm.MMT_MARKET_PRICE);

        long handle = consumer.registerClient(req, client);
        try {
            boolean done = latch.await(timeout.toMillis(), TimeUnit.MILLISECONDS);
            if (!done) {
                throw new ChainReadException("Timeout waiting for chain page: " + chainRic);
            }
            if (failure.get() != null) {
                throw new ChainReadException("Chain read failed for " + chainRic + ": " + failure.get());
            }
            ChainPage page = pageRef.get();
            if (page == null) {
                throw new ChainReadException("No refresh payload for chain RIC: " + chainRic);
            }
            return page;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ChainReadException("Interrupted reading chain " + chainRic, e);
        } finally {
            consumer.unregister(handle);
        }
    }

    private static void mergeAccumulator(PageAccumulator acc, Msg msg) {
        if (msg.payload().dataType() != DataType.DataTypes.FIELD_LIST) {
            return;
        }
        FieldList fieldList = msg.payload().fieldList();
        for (FieldEntry fe : fieldList) {
            int fid = fe.fieldId();
            if (fid == EmaReutersChainPublisher.FID_REF_COUNT) {
                acc.refCount = fe.uintValue();
            } else if (fid == EmaReutersChainPublisher.FID_LONG_LINK1) {
                String chunk = readLongLink1(fe);
                if (StringUtils.hasText(chunk)) {
                    if (!acc.longLink1.isEmpty()) {
                        acc.longLink1.append(' ');
                    }
                    acc.longLink1.append(chunk.trim());
                }
            } else if (fid == EmaReutersChainPublisher.FID_NEXT_LR) {
                String next = readAsciiToken(fe);
                if (StringUtils.hasText(next)) {
                    acc.nextLr = next.trim();
                }
            }
        }
    }

    private static String readLongLink1(FieldEntry fe) {
        int lt = fe.loadType();
        if (lt == DataType.DataTypes.ASCII) {
            return fe.ascii().ascii();
        }
        if (lt == DataType.DataTypes.RMTES) {
            return fe.rmtes().rmtes().toString();
        }
        if (lt == DataType.DataTypes.UTF8) {
            return fe.utf8().string();
        }
        log.debug("Unexpected LONG_LINK1 loadType={} for fid={}", lt, fe.fieldId());
        return fe.ascii().ascii();
    }

    private static String readAsciiToken(FieldEntry fe) {
        int lt = fe.loadType();
        if (lt == DataType.DataTypes.ASCII) {
            return fe.ascii().ascii();
        }
        if (lt == DataType.DataTypes.RMTES) {
            return fe.rmtes().rmtes().toString();
        }
        if (lt == DataType.DataTypes.UTF8) {
            return fe.utf8().string();
        }
        return fe.ascii().ascii();
    }

    private static String emptyToNull(String s) {
        return StringUtils.hasText(s) ? s : null;
    }

    private record ChainPage(List<String> constituents, String nextChainRicOrNull) {}

    private static final class PageAccumulator {
        private final StringBuilder longLink1 = new StringBuilder();
        private String nextLr;
        @SuppressWarnings("unused")
        private long refCount = -1;

        ChainPage toChainPage() {
            return new ChainPage(ReutersChainCodec.splitConstituents(longLink1.toString()), nextLr);
        }
    }
}
