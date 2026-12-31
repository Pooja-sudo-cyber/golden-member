package com.cbchp.golden.domain;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/**
 * A cleaned copy of one {@link SourceRecord}. Display values are kept as received; {@code *Key} values are for matching.
 */
public record CleanMember(
        String memberKey,
        String firstName,
        String lastName,
        String firstNameKey,
        String lastNameKey,
        String sex,
        Integer birthYear,
        String preferredLanguage,
        String phoneDisplay,
        String phoneDigits,
        String careManager,
        RiskLevel riskLevel,
        List<String> openGaps,
        Instant lastContactAt,
        ContactOutcome lastContactOutcome,
        Consent consent,
        LocalDate deceasedDate,
        Instant eventTime,
        LocalDate snapshotDate,
        long sequence) {
}
