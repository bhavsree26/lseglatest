package com.lseg.publisher.lseg;

import java.time.Duration;
import java.util.List;

/**
 * Resolves a Reuters/LSEG chain RIC to constituent RICs using EMA consumer APIs.
 * Enable with {@code lseg.ema.consumer.enabled=true} and configure RTDS/ADS access.
 *
 * <p>Production checklist (see also {@link EmaLsegChainReader}):
 * <ul>
 *   <li>Prove against real RTDS: service name, chain RICs, FIDs, {@code LONG_LINK1} encoding.</li>
 *   <li>Monitor Micrometer {@code lseg.chain.read} / {@code lseg.chain.pages} and Actuator {@code emaConsumer} health.</li>
 *   <li>Do not call before the consumer dispatch lifecycle has started (after context refresh).</li>
 * </ul>
 */
public interface LsegChainReader {

    /**
     * Same as {@link #readConstituentRics(String, Duration)} using the configured default timeout
     * ({@code lseg.ema.consumer.chain-read-timeout}).
     */
    List<String> readConstituentRics(String chainRic);

    /**
     * Walks the chain starting at {@code chainRic}, following {@code NEXT_LR} until exhausted.
     *
     * @param chainRic root chain instrument, e.g. {@code 0#CHAIN.EXAMPLE}
     * @param timeout  overall deadline for all pages
     * @return merged constituent RICs in encounter order (may contain duplicates if feed repeats)
     */
    List<String> readConstituentRics(String chainRic, Duration timeout);
}
