package com.cbchp.golden.outcome;

import com.cbchp.golden.domain.ContactOutcome;
import jakarta.validation.constraints.NotNull;

import java.time.OffsetDateTime;

/** @param contactedAt optional; defaults to now. Any offset is accepted and stored as UTC. */
public record OutcomeRequest(@NotNull ContactOutcome result, OffsetDateTime contactedAt) {
}
