package com.cbchp.golden.domain;

import java.util.Arrays;
import java.util.Optional;

/** Outreach consent. REVOKED = do not contact; UNKNOWN = not yet asked. */
public enum Consent {
    GRANTED("granted"),
    REVOKED("revoked"),
    UNKNOWN("unknown");

    private final String value;

    Consent(String value) {
        this.value = value;
    }

    public String value() {
        return value;
    }

    public static Optional<Consent> fromValue(String value) {
        if (value == null) {
            return Optional.empty();
        }
        String trimmed = value.trim();
        return Arrays.stream(values()).filter(c -> c.value.equalsIgnoreCase(trimmed)).findFirst();
    }
}
