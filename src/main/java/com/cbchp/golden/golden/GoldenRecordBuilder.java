package com.cbchp.golden.golden;

import com.cbchp.golden.domain.ClaimRecord;
import com.cbchp.golden.domain.CleanMember;
import com.cbchp.golden.domain.Consent;
import com.cbchp.golden.domain.ContactOutcome;
import com.cbchp.golden.domain.GapStatus;
import com.cbchp.golden.domain.GoldenRecord;
import com.cbchp.golden.domain.Outcome;
import com.cbchp.golden.domain.RiskLevel;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Pure function: cleaned rows + claims + outcomes -> one golden record.
 * <ul>
 *   <li>Each field takes the value from the row with the newest event time (rows arrive pre-sorted).</li>
 *   <li>Consent is conservative: any {@code revoked} row makes the record revoked.</li>
 *   <li>Any reported death date marks the record deceased.</li>
 *   <li>A newer saved outcome replaces the last contact.</li>
 * </ul>
 */
@Component
public class GoldenRecordBuilder {

    private final ClaimGapMapping claimGapMapping;

    public GoldenRecordBuilder(ClaimGapMapping claimGapMapping) {
        this.claimGapMapping = claimGapMapping;
    }

    public GoldenRecord build(String tenantId, String goldenId, List<CleanMember> rowsOldestFirst,
                              List<ClaimRecord> claims, List<Outcome> outcomes) {
        String firstName = null, lastName = null, language = null, phoneDisplay = null, phoneDigits = null;
        String careManager = null;
        RiskLevel risk = null;
        List<String> gaps = List.of();
        Consent consent = Consent.UNKNOWN;
        boolean anyRevoked = false;
        boolean deceased = false;
        Instant lastContactAt = null;
        ContactOutcome lastOutcome = null;

        for (CleanMember row : rowsOldestFirst) {      // later rows overwrite earlier ones
            firstName = coalesce(row.firstName(), firstName);
            lastName = coalesce(row.lastName(), lastName);
            language = coalesce(row.preferredLanguage(), language);
            phoneDisplay = coalesce(row.phoneDisplay(), phoneDisplay);
            phoneDigits = coalesce(row.phoneDigits(), phoneDigits);
            careManager = coalesce(row.careManager(), careManager);
            risk = coalesce(row.riskLevel(), risk);
            gaps = row.openGaps();
            consent = row.consent();
            anyRevoked |= row.consent() == Consent.REVOKED;
            deceased |= row.deceasedDate() != null;
            if (row.lastContactAt() != null && (lastContactAt == null || row.lastContactAt().isAfter(lastContactAt))) {
                lastContactAt = row.lastContactAt();
                lastOutcome = row.lastContactOutcome();
            }
        }
        if (anyRevoked) {
            consent = Consent.REVOKED;
        }

        Optional<Outcome> newestOutcome = outcomes.stream().max(Comparator.comparing(Outcome::contactedAt));
        if (newestOutcome.isPresent()
                && (lastContactAt == null || newestOutcome.get().contactedAt().isAfter(lastContactAt))) {
            lastContactAt = newestOutcome.get().contactedAt();
            lastOutcome = newestOutcome.get().result();
        }

        List<String> memberKeys = rowsOldestFirst.stream().map(CleanMember::memberKey).distinct().sorted().toList();
        return new GoldenRecord(goldenId, tenantId, memberKeys, firstName, lastName, language, phoneDisplay,
                phoneDigits, careManager, risk, gapStatuses(gaps, claims), lastContactAt, lastOutcome, consent,
                deceased, rowsOldestFirst.size());
    }

    /** Open gaps first, possibly-closed last, then by code. */
    private List<GapStatus> gapStatuses(List<String> gaps, List<ClaimRecord> claims) {
        List<GapStatus> result = new ArrayList<>();
        for (String gap : gaps) {
            Optional<ClaimRecord> evidence = claims.stream()
                    .filter(c -> claimGapMapping.gapFor(c.code()).map(gap::equals).orElse(false))
                    .max(Comparator.comparing(ClaimRecord::serviceDate));
            result.add(evidence
                    .map(c -> new GapStatus(gap, true, c.code(), c.serviceDate()))
                    .orElse(GapStatus.open(gap)));
        }
        result.sort(Comparator.comparing(GapStatus::possiblyClosed).thenComparing(GapStatus::code));
        return List.copyOf(result);
    }

    private static <T> T coalesce(T newer, T older) {
        return newer != null ? newer : older;
    }
}
