package com.cbchp.golden.domain;

import java.time.Instant;
import java.util.List;

/** One real member, derived from all source records in its cluster. Always rebuildable. */
public record GoldenRecord(
        String goldenId,
        String tenantId,
        List<String> memberKeys,
        String firstName,
        String lastName,
        String preferredLanguage,
        String phoneDisplay,
        String phoneDigits,
        String careManager,
        RiskLevel riskLevel,
        List<GapStatus> gaps,
        Instant lastContactAt,
        ContactOutcome lastContactOutcome,
        Consent consent,
        boolean deceased,
        int sourceRecordCount) {

    public long openGapCount() {
        return gaps.stream().filter(g -> !g.possiblyClosed()).count();
    }
}
