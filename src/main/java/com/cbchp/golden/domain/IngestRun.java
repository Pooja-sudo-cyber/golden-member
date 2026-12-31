package com.cbchp.golden.domain;

import java.time.Instant;
import java.util.Map;

/** Summary of one ingest call. Holds counts and reason codes only, never member data. */
public record IngestRun(
        String runId,
        String tenantId,
        String kind,
        Instant startedAt,
        int received,
        int inserted,
        int duplicates,
        int rejected,
        Map<String, Integer> rejectReasons,
        Map<String, Integer> unknownFields) {
}
