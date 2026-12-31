package com.cbchp.golden.query;

import com.cbchp.golden.domain.GoldenRecord;

import java.time.Instant;
import java.util.Comparator;

/**
 * One ordering for search and worklist, chosen to close the most gaps before measure-year end:
 * most open gaps, then highest risk, then longest since last contact (never contacted first), then golden ID.
 */
public final class MemberPriority {

    public static final Comparator<GoldenRecord> ORDER = Comparator
            .comparingLong(GoldenRecord::openGapCount).reversed()
            .thenComparing(Comparator.comparingInt((GoldenRecord r) -> r.riskLevel() == null ? 0 : r.riskLevel().rank())
                    .reversed())
            .thenComparing(GoldenRecord::lastContactAt, Comparator.nullsFirst(Comparator.<Instant>naturalOrder()))
            .thenComparing(GoldenRecord::goldenId);

    private MemberPriority() {
    }
}
