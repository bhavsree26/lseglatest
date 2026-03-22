package com.lseg.publisher.config;

import com.refinitiv.ema.access.OmmProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.SmartLifecycle;
import org.springframework.stereotype.Component;

/**
 * EMA requires periodic {@link OmmProvider#dispatch(long)} on a worker thread so provider I/O progresses.
 */
@Component
@ConditionalOnProperty(name = "lseg.ema.mode", havingValue = "ema-ni-provider")
public class EmaNiProviderDispatchLifecycle implements SmartLifecycle {

    private static final Logger log = LoggerFactory.getLogger(EmaNiProviderDispatchLifecycle.class);

    private final OmmProvider provider;
    private volatile boolean running;
    private Thread dispatchThread;

    public EmaNiProviderDispatchLifecycle(OmmProvider provider) {
        this.provider = provider;
    }

    @Override
    public void start() {
        running = true;
        dispatchThread = Thread.ofVirtual()
                .name("ema-ni-provider-dispatch")
                .start(this::dispatchLoop);
    }

    private void dispatchLoop() {
        while (running && !Thread.currentThread().isInterrupted()) {
            try {
                provider.dispatch(1000);
            } catch (Exception e) {
                log.warn("EMA NI provider dispatch error", e);
            }
        }
    }

    @Override
    public void stop() {
        running = false;
        if (dispatchThread != null) {
            dispatchThread.interrupt();
        }
    }

    @Override
    public boolean isRunning() {
        return running;
    }

    @Override
    public int getPhase() {
        return Integer.MAX_VALUE;
    }
}
