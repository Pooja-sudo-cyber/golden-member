package com.cbchp.golden.domain;

import com.fasterxml.jackson.databind.JsonNode;

import java.time.Instant;
import java.time.LocalDate;

/**
 * A member record exactly as received. Never modified, so golden records and undone merges can always be rebuilt.
 *
 * @param memberKey   source key, trimmed and upper-cased
 * @param contentHash SHA-256 of the canonical JSON of {@code raw}
 * @param sequence    tenant-wide arrival order, used only as the last tie-break
 */
public record SourceRecord(
        String tenantId,
        String memberKey,
        String contentHash,
        JsonNode raw,
        LocalDate snapshotDate,
        String ingestRunId,
        long sequence,
        Instant receivedAt) {
}
