package com.lseg.publisher.service;

import com.lseg.publisher.config.NonProdPublishAllowlistProperties;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class NonProdLsegPublishGateTest {

    @Test
    void prodProfile_alwaysPermits() {
        MockEnvironment env = new MockEnvironment();
        env.setActiveProfiles("prod", "uat");
        NonProdPublishAllowlistProperties p = new NonProdPublishAllowlistProperties();
        p.setRestrictToAllowlist(true);
        p.setAllowedBaskets(List.of("ONLY-ONE"));
        NonProdLsegPublishGate gate = new NonProdLsegPublishGate(env, p);
        assertThat(gate.isPublishPermitted("OTHER")).isTrue();
    }

    @Test
    void nonProd_restrictionOff_permitsAll() {
        MockEnvironment env = new MockEnvironment();
        env.setActiveProfiles("dev");
        NonProdPublishAllowlistProperties p = new NonProdPublishAllowlistProperties();
        p.setRestrictToAllowlist(false);
        p.setAllowedBaskets(List.of("A"));
        NonProdLsegPublishGate gate = new NonProdLsegPublishGate(env, p);
        assertThat(gate.isPublishPermitted("B")).isTrue();
    }

    @Test
    void nonProd_restrictionOn_emptyAllowlist_blocks() {
        MockEnvironment env = new MockEnvironment();
        env.setActiveProfiles("local");
        NonProdPublishAllowlistProperties p = new NonProdPublishAllowlistProperties();
        p.setRestrictToAllowlist(true);
        NonProdLsegPublishGate gate = new NonProdLsegPublishGate(env, p);
        assertThat(gate.isPublishPermitted("ANY")).isFalse();
        assertThat(gate.detailForSkip()).isEqualTo(NonProdLsegPublishGate.DETAIL_ALLOWLIST_EMPTY);
    }

    @Test
    void nonProd_restrictionOn_listEnforced() {
        MockEnvironment env = new MockEnvironment();
        env.setActiveProfiles("uat");
        NonProdPublishAllowlistProperties p = new NonProdPublishAllowlistProperties();
        p.setRestrictToAllowlist(true);
        p.setAllowedBasketsCsv(" B1 , B2");
        NonProdLsegPublishGate gate = new NonProdLsegPublishGate(env, p);
        assertThat(gate.isPublishPermitted("B1")).isTrue();
        assertThat(gate.isPublishPermitted("B2")).isTrue();
        assertThat(gate.isPublishPermitted("B3")).isFalse();
        assertThat(gate.detailForSkip()).isEqualTo(NonProdLsegPublishGate.DETAIL_NOT_ON_ALLOWLIST);
    }

    @Test
    void nonProd_suffixEnforced_ignoresCsvAllowlist() {
        MockEnvironment env = new MockEnvironment();
        env.setActiveProfiles("local");
        NonProdPublishAllowlistProperties p = new NonProdPublishAllowlistProperties();
        p.setRestrictToAllowlist(true);
        p.setAllowedBasketsCsv("B1");
        p.setAllowedBasketNameSuffix("test");
        NonProdLsegPublishGate gate = new NonProdLsegPublishGate(env, p);
        assertThat(gate.isPublishPermitted("B1")).isFalse();
        assertThat(gate.isPublishPermitted("my-basket-test")).isTrue();
        assertThat(gate.isPublishPermitted("my-basket-te")).isFalse();
        assertThat(gate.detailForSkip()).isEqualTo(NonProdLsegPublishGate.DETAIL_SUFFIX_MISMATCH);
    }
}
