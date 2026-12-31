package com.cbchp.golden.query;

import com.cbchp.golden.domain.GapStatus;
import com.cbchp.golden.domain.GoldenRecord;

import java.time.Instant;
import java.util.List;

/**
 * What an agent sees: only what it needs to decide whom to call. Consent, care manager, sex and birth year are
 * deliberately omitted (consent is implied by visibility; care manager is implied by the token).
 */
public record MemberView(
        String goldenId,
        String firstName,
        String lastName,
        String preferredLanguage,
        String phone,
        String riskLevel,
        List<GapStatus> openGaps,
        Instant lastContactAt,
        String lastContactOutcome,
        List<String> sourceMemberKeys) {

    public static MemberView of(GoldenRecord r) {
        return new MemberView(r.goldenId(), r.firstName(), r.lastName(), r.preferredLanguage(), r.phoneDisplay(),
                r.riskLevel() == null ? null : r.riskLevel().label(), r.gaps(), r.lastContactAt(),
                r.lastContactOutcome() == null ? null : r.lastContactOutcome().value(), r.memberKeys());
    }
}
