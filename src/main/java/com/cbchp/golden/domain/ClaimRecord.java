package com.cbchp.golden.domain;

import java.time.LocalDate;

/** A recent claim, stored alongside (not inside) golden records. */
public record ClaimRecord(
        String tenantId,
        String memberKey,
        String code,
        LocalDate serviceDate,
        LocalDate receivedDate,
        String contentHash,
        String ingestRunId) {
}
