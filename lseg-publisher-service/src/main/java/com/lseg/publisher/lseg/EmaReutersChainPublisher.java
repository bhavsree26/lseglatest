package com.lseg.publisher.lseg;

import com.refinitiv.ema.access.EmaFactory;
import com.refinitiv.ema.access.FieldList;
import com.refinitiv.ema.access.OmmProvider;
import com.refinitiv.ema.access.OmmState;
import com.refinitiv.ema.access.RefreshMsg;
import com.refinitiv.ema.access.UpdateMsg;
import com.refinitiv.ema.rdm.EmaRdm;

import java.util.List;

/**
 * Submits Reuters/LSEG <strong>chain</strong> images as Market Price refresh/update via EMA NI Provider.
 * Uses standard chain-related field IDs (REF_COUNT, LONG_LINK1, optional NEXT_LR for multi-page chains).
 * <p>
 * Confirm FIDs and {@code LONG_LINK1} encoding (spacing, RMTES) against your ADS
 * {@link com.refinitiv.ema.rdm.DataDictionary} and contribution guidelines.
 */
public final class EmaReutersChainPublisher {

    /**
     * Plain description of chain fields before they are encoded into a {@link FieldList}.
     * Use in tests (and call-sites) without depending on EMA decode APIs.
     */
    public record ReutersChainSnapshot(int refCount, String longLink1, String nextChainRicOrNull) {}

    /** REF_COUNT — number of references in this chain row */
    public static final int FID_REF_COUNT = 237;
    /** LONG_LINK1 — chain link payload (often space-separated RICs) */
    public static final int FID_LONG_LINK1 = 240;
    /** NEXT_LR — next chain RIC when the chain spans multiple records */
    public static final int FID_NEXT_LR = 326;

    private EmaReutersChainPublisher() {}

    public static ReutersChainSnapshot snapshot(List<String> constituentRics, String nextChainRicOrNull) {
        String next = (nextChainRicOrNull == null || nextChainRicOrNull.isEmpty()) ? null : nextChainRicOrNull;
        return new ReutersChainSnapshot(constituentRics.size(), joinChainLinks(constituentRics), next);
    }

    public static FieldList buildChainFieldList(List<String> constituentRics, String nextChainRicOrNull) {
        ReutersChainSnapshot snap = snapshot(constituentRics, nextChainRicOrNull);
        FieldList fieldList = EmaFactory.createFieldList();
        fieldList.add(EmaFactory.createFieldEntry().uintValue(FID_REF_COUNT, snap.refCount()));
        fieldList.add(EmaFactory.createFieldEntry().ascii(FID_LONG_LINK1, snap.longLink1()));
        if (snap.nextChainRicOrNull() != null) {
            fieldList.add(EmaFactory.createFieldEntry().ascii(FID_NEXT_LR, snap.nextChainRicOrNull()));
        }
        return fieldList;
    }

    private static String joinChainLinks(List<String> rics) {
        return String.join(" ", rics);
    }

    public static void submitChainRefresh(
            OmmProvider provider,
            long handle,
            String serviceName,
            String chainRic,
            List<String> constituents,
            String nextChainRicOrNull,
            boolean complete) {
        FieldList fieldList = buildChainFieldList(constituents, nextChainRicOrNull);
        RefreshMsg refresh = EmaFactory.createRefreshMsg()
                .serviceName(serviceName)
                .name(chainRic)
                .domainType(EmaRdm.MMT_MARKET_PRICE)
                .state(
                        OmmState.StreamState.OPEN,
                        OmmState.DataState.OK,
                        OmmState.StatusCode.NONE,
                        "Chain refresh")
                .payload(fieldList)
                .complete(complete);
        provider.submit(refresh, handle);
    }

    public static void submitChainUpdate(
            OmmProvider provider,
            long handle,
            String serviceName,
            String chainRic,
            List<String> constituents,
            String nextChainRicOrNull) {
        FieldList fieldList = buildChainFieldList(constituents, nextChainRicOrNull);
        UpdateMsg update = EmaFactory.createUpdateMsg()
                .serviceName(serviceName)
                .name(chainRic)
                .domainType(EmaRdm.MMT_MARKET_PRICE)
                .payload(fieldList);
        provider.submit(update, handle);
    }
}
