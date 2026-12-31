package com.cbchp.golden.ingest;

import java.util.List;

/**
 * @param rejectReason  a reason code (never member data), or {@code null} when valid
 * @param unknownFields field names not in the metadata contract; kept in the raw row, not exposed
 */
public record ValidationResult(String rejectReason, List<String> unknownFields) {

    public boolean valid() {
        return rejectReason == null;
    }

    static ValidationResult reject(String reason) {
        return new ValidationResult(reason, List.of());
    }
}
