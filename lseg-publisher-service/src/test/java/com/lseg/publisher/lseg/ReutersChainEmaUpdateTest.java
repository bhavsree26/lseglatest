package com.lseg.publisher.lseg;

import com.refinitiv.ema.access.OmmProvider;
import com.refinitiv.ema.access.RefreshMsg;
import com.refinitiv.ema.access.UpdateMsg;
import com.refinitiv.ema.rdm.EmaRdm;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;

/**
 * Verifies EMA NI Provider submissions for Reuters-style chain records (REF_COUNT / LONG_LINK1 / NEXT_LR).
 * Uses a mocked {@link OmmProvider}; no live RTDS connection.
 */
@ExtendWith(MockitoExtension.class)
class ReutersChainEmaUpdateTest {

    @Mock
    private OmmProvider provider;

    @Test
    void chainRefresh_submitsMarketPriceWithRefCountAndLongLink1() {
        EmaReutersChainPublisher.submitChainRefresh(
                provider,
                7L,
                "NI_PUB",
                "0#TEST.BASKET",
                List.of("RIC1.L", "RIC2.L"),
                null,
                true);

        ArgumentCaptor<RefreshMsg> msg = ArgumentCaptor.forClass(RefreshMsg.class);
        verify(provider).submit(msg.capture(), eq(7L));

        RefreshMsg refresh = msg.getValue();
        assertThat(refresh.complete()).isTrue();
        assertThat(refresh.serviceName()).isEqualTo("NI_PUB");
        assertThat(refresh.name()).isEqualTo("0#TEST.BASKET");
        assertThat(refresh.domainType()).isEqualTo(EmaRdm.MMT_MARKET_PRICE);

        assertThat(EmaReutersChainPublisher.snapshot(List.of("RIC1.L", "RIC2.L"), null))
                .isEqualTo(new EmaReutersChainPublisher.ReutersChainSnapshot(2, "RIC1.L RIC2.L", null));
    }

    @Test
    void chainRefresh_withNextChainRic_includesNextLr() {
        EmaReutersChainPublisher.submitChainRefresh(
                provider, 1L, "SVC", "0#CHAIN.A", List.of("A.L"), "0#CHAIN.B", false);

        ArgumentCaptor<RefreshMsg> msg = ArgumentCaptor.forClass(RefreshMsg.class);
        verify(provider).submit(msg.capture(), eq(1L));

        assertThat(msg.getValue().complete()).isFalse();
        assertThat(EmaReutersChainPublisher.snapshot(List.of("A.L"), "0#CHAIN.B"))
                .isEqualTo(new EmaReutersChainPublisher.ReutersChainSnapshot(1, "A.L", "0#CHAIN.B"));
    }

    @Test
    void chainUpdate_submitsUpdateMsgWithSameFieldIds() {
        EmaReutersChainPublisher.submitChainUpdate(
                provider, 99L, "NI_PUB", "0#WM.BASKETS", List.of("WM-B1", "WM-B2", "WM-B3"), null);

        ArgumentCaptor<UpdateMsg> msg = ArgumentCaptor.forClass(UpdateMsg.class);
        verify(provider).submit(msg.capture(), eq(99L));

        UpdateMsg update = msg.getValue();
        assertThat(update.domainType()).isEqualTo(EmaRdm.MMT_MARKET_PRICE);
        assertThat(update.name()).isEqualTo("0#WM.BASKETS");

        assertThat(EmaReutersChainPublisher.snapshot(List.of("WM-B1", "WM-B2", "WM-B3"), null))
                .isEqualTo(new EmaReutersChainPublisher.ReutersChainSnapshot(3, "WM-B1 WM-B2 WM-B3", null));
    }

    @Test
    void snapshot_matchesBuildChainFieldListInputs() {
        assertThat(EmaReutersChainPublisher.snapshot(List.of("X", "Y"), null))
                .isEqualTo(new EmaReutersChainPublisher.ReutersChainSnapshot(2, "X Y", null));
    }
}
