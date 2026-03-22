package com.lseg.publisher.lseg;

import java.util.Arrays;
import java.util.List;

/**
 * Parses {@code LONG_LINK1}-style chain payloads (whitespace-separated RICs).
 * Does not depend on EMA decode; safe for unit tests.
 */
public final class ReutersChainCodec {

    private ReutersChainCodec() {}

    public static List<String> splitConstituents(String longLink1Field) {
        if (longLink1Field == null || longLink1Field.isEmpty()) {
            return List.of();
        }
        return Arrays.stream(longLink1Field.trim().split("\\s+"))
                .filter(s -> !s.isEmpty())
                .toList();
    }
}
