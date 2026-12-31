package com.cbchp.golden.ingest;

import com.cbchp.golden.cleaning.TimestampParser;
import com.cbchp.golden.domain.Consent;
import com.cbchp.golden.domain.ContactOutcome;
import com.cbchp.golden.domain.RiskLevel;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Year;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Set;

/**
 * Checks records against the metadata contract. Assumption: fields may be added, never renamed or removed, so
 * unknown fields are reported and kept, while missing required fields reject the record.
 */
@Component
public class RecordValidator {

    static final Set<String> MEMBER_FIELDS = Set.of(
            "member_key", "first_name", "last_name", "sex", "birth_year", "preferred_language", "phone",
            "care_manager", "risk_level", "open_gaps", "last_contact_at", "last_contact_outcome",
            "outreach_consent", "deceased_date");

    private static final List<String> MEMBER_REQUIRED = List.of(
            "member_key", "first_name", "last_name", "birth_year", "care_manager", "risk_level",
            "open_gaps", "outreach_consent");

    static final Set<String> CLAIM_FIELDS = Set.of("member_key", "code", "service_date", "received_date", "note");

    private final Clock clock;

    public RecordValidator(Clock clock) {
        this.clock = clock;
    }

    public ValidationResult validateMember(JsonNode record) {
        if (record == null || !record.isObject()) {
            return ValidationResult.reject("not_an_object");
        }
        for (String field : MEMBER_REQUIRED) {
            if (!record.hasNonNull(field) || (record.get(field).isTextual() && record.get(field).asText().isBlank())) {
                return ValidationResult.reject("missing_" + field);
            }
        }
        JsonNode birthYear = record.get("birth_year");
        int currentYear = Year.now(clock).getValue();
        if (!birthYear.canConvertToInt() || birthYear.asInt() < 1900 || birthYear.asInt() > currentYear) {
            return ValidationResult.reject("invalid_birth_year");
        }
        if (RiskLevel.fromLabel(record.get("risk_level").asText()).isEmpty()) {
            return ValidationResult.reject("invalid_risk_level");
        }
        if (Consent.fromValue(record.get("outreach_consent").asText()).isEmpty()) {
            return ValidationResult.reject("invalid_outreach_consent");
        }
        if (!record.get("open_gaps").isArray()) {
            return ValidationResult.reject("invalid_open_gaps");
        }
        if (record.hasNonNull("last_contact_outcome")
                && ContactOutcome.fromValue(record.get("last_contact_outcome").asText()).isEmpty()) {
            return ValidationResult.reject("invalid_last_contact_outcome");
        }
        if (record.hasNonNull("last_contact_at")
                && TimestampParser.toUtc(record.get("last_contact_at").asText()).isEmpty()) {
            return ValidationResult.reject("invalid_last_contact_at");
        }
        if (record.hasNonNull("deceased_date")
                && TimestampParser.toDate(record.get("deceased_date").asText()).isEmpty()) {
            return ValidationResult.reject("invalid_deceased_date");
        }
        return new ValidationResult(null, unknownFields(record, MEMBER_FIELDS));
    }

    public ValidationResult validateClaim(JsonNode record) {
        if (record == null || !record.isObject()) {
            return ValidationResult.reject("not_an_object");
        }
        for (String field : List.of("member_key", "code", "service_date")) {
            if (!record.hasNonNull(field) || record.get(field).asText().isBlank()) {
                return ValidationResult.reject("missing_" + field);
            }
        }
        if (TimestampParser.toDate(record.get("service_date").asText()).isEmpty()) {
            return ValidationResult.reject("invalid_service_date");
        }
        return new ValidationResult(null, unknownFields(record, CLAIM_FIELDS));
    }

    private static List<String> unknownFields(JsonNode record, Set<String> known) {
        List<String> unknown = new ArrayList<>();
        Iterator<String> names = record.fieldNames();
        while (names.hasNext()) {
            String name = names.next();
            if (!known.contains(name)) {
                unknown.add(name);
            }
        }
        return unknown;
    }
}
