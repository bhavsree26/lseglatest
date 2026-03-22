package com.lseg.publisher.lseg;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ReutersChainCodecTest {

    @Test
    void splitsWhitespaceSeparatedRics() {
        assertThat(ReutersChainCodec.splitConstituents("ABC.L DEF.L"))
                .containsExactly("ABC.L", "DEF.L");
    }

    @Test
    void emptyAndBlank() {
        assertThat(ReutersChainCodec.splitConstituents("")).isEmpty();
        assertThat(ReutersChainCodec.splitConstituents("   ")).isEmpty();
    }
}
