package com.cbchp.golden.domain;

import java.util.Arrays;
import java.util.Optional;

/** Risk stratification level; {@code rank} drives worklist priority (higher first). */
public enum RiskLevel {
    VERY_HIGH("Very High", 4),
    HIGH("High", 3),
    MODERATE("Moderate", 2),
    LOW("Low", 1);

    private final String label;
    private final int rank;

    RiskLevel(String label, int rank) {
        this.label = label;
        this.rank = rank;
    }

    public String label() {
        return label;
    }

    public int rank() {
        return rank;
    }

    public static Optional<RiskLevel> fromLabel(String value) {
        if (value == null) {
            return Optional.empty();
        }
        String trimmed = value.trim();
        return Arrays.stream(values()).filter(r -> r.label.equalsIgnoreCase(trimmed)).findFirst();
    }
}
