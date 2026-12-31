package com.cbchp.golden.domain;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

import java.util.Arrays;
import java.util.Optional;

/** Result of an outreach attempt. */
public enum ContactOutcome {
    REACHED("reached"),
    VOICEMAIL("voicemail"),
    NO_ANSWER("no_answer"),
    WRONG_NUMBER("wrong_number");

    private final String value;

    ContactOutcome(String value) {
        this.value = value;
    }

    @JsonValue
    public String value() {
        return value;
    }

    public static Optional<ContactOutcome> fromValue(String value) {
        if (value == null) {
            return Optional.empty();
        }
        String trimmed = value.trim();
        return Arrays.stream(values()).filter(o -> o.value.equalsIgnoreCase(trimmed)).findFirst();
    }

    @JsonCreator
    public static ContactOutcome fromJson(String value) {
        return fromValue(value).orElseThrow(() -> new IllegalArgumentException("Unknown outcome"));
    }
}
