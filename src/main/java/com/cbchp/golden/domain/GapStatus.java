package com.cbchp.golden.domain;

import java.time.LocalDate;

/**
 * One open care gap. {@code possiblyClosed} is only a hint from a recent claim; the gap is never closed automatically.
 */
public record GapStatus(String code, boolean possiblyClosed, String evidenceClaimCode, LocalDate evidenceServiceDate) {

    public static GapStatus open(String code) {
        return new GapStatus(code, false, null, null);
    }
}
