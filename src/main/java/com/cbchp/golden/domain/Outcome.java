package com.cbchp.golden.domain;

import java.time.Instant;

/** A persisted outreach outcome for one golden record. */
public record Outcome(
        String outcomeId,
        String tenantId,
        String goldenId,
        ContactOutcome result,
        Instant contactedAt,
        Instant recordedAt,
        boolean recordedWhileMerged) {

    public Outcome flagRecordedWhileMerged() {
        return new Outcome(outcomeId, tenantId, goldenId, result, contactedAt, recordedAt, true);
    }
}
