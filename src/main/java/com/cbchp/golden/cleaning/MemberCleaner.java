package com.cbchp.golden.cleaning;

import com.cbchp.golden.domain.CleanMember;
import com.cbchp.golden.domain.Consent;
import com.cbchp.golden.domain.ContactOutcome;
import com.cbchp.golden.domain.RiskLevel;
import com.cbchp.golden.domain.SourceRecord;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Locale;
import java.util.TreeSet;

/**
 * Produces a cleaned copy of a stored record. The raw record is never changed, and the replay hash is taken on the
 * raw record, so cleaning rules can evolve without breaking idempotency. Input has already passed validation.
 */
@Component
public class MemberCleaner {

    public CleanMember clean(SourceRecord record) {
        JsonNode raw = record.raw();
        String firstName = text(raw, "first_name");
        String lastName = text(raw, "last_name");
        String phone = text(raw, "phone");
        Instant lastContactAt = TimestampParser.toUtc(text(raw, "last_contact_at")).orElse(null);
        LocalDate snapshot = record.snapshotDate();

        Instant eventTime = lastContactAt != null
                ? lastContactAt
                : (snapshot != null ? snapshot.atStartOfDay(ZoneOffset.UTC).toInstant() : record.receivedAt());

        return new CleanMember(
                record.memberKey(),
                firstName,
                lastName,
                NameNormalizer.matchKey(firstName),
                NameNormalizer.matchKey(lastName),
                upper(text(raw, "sex")),
                raw.hasNonNull("birth_year") ? raw.get("birth_year").asInt() : null,
                lower(text(raw, "preferred_language")),
                phone,
                digits(phone),
                text(raw, "care_manager"),
                RiskLevel.fromLabel(text(raw, "risk_level")).orElse(null),
                gaps(raw.get("open_gaps")),
                lastContactAt,
                ContactOutcome.fromValue(text(raw, "last_contact_outcome")).orElse(null),
                Consent.fromValue(text(raw, "outreach_consent")).orElse(Consent.UNKNOWN),
                TimestampParser.toDate(text(raw, "deceased_date")).orElse(null),
                eventTime,
                snapshot,
                record.sequence());
    }

    /** Trimmed text; blank becomes null. */
    static String text(JsonNode node, String field) {
        JsonNode value = node.get(field);
        if (value == null || value.isNull()) {
            return null;
        }
        String trimmed = value.asText().trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private static String digits(String phone) {
        if (phone == null) {
            return null;
        }
        String digits = phone.replaceAll("\\D", "");
        return digits.isEmpty() ? null : digits;
    }

    private static List<String> gaps(JsonNode array) {
        TreeSet<String> codes = new TreeSet<>();
        if (array != null && array.isArray()) {
            array.forEach(code -> {
                String value = code.asText().trim().toUpperCase(Locale.ROOT);
                if (!value.isEmpty()) {
                    codes.add(value);
                }
            });
        }
        return List.copyOf(codes);
    }

    private static String upper(String value) {
        return value == null ? null : value.toUpperCase(Locale.ROOT);
    }

    private static String lower(String value) {
        return value == null ? null : value.toLowerCase(Locale.ROOT);
    }
}
