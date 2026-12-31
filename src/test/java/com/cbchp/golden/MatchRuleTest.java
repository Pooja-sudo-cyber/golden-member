package com.cbchp.golden;

import com.cbchp.golden.cleaning.NameNormalizer;
import com.cbchp.golden.cleaning.NicknameDictionary;
import com.cbchp.golden.domain.CleanMember;
import com.cbchp.golden.domain.Consent;
import com.cbchp.golden.domain.RiskLevel;
import com.cbchp.golden.matching.MatchDecision;
import com.cbchp.golden.matching.MatchRule;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class MatchRuleTest {

    private final MatchRule rule = new MatchRule(new NicknameDictionary());

    @Test
    void nicknameWithAllFieldsEqualMerges() {
        var a = member("SYN-M-658373", "Raymond", "Ashby", "M", 1976, "9095550138");
        var b = member("SYN-M-311972", "Ray", "Ashby", "M", 1976, "9095550138");
        assertThat(rule.evaluate(a, b).decision()).isEqualTo(MatchDecision.AUTO_MERGE);
    }

    @Test
    void sameNameAndYearWithDifferentPhoneIsOnlyBorderline() {
        var a = member("SYN-M-653112", "Hiroshi", "Yarbrough", "M", 1948, "9095550166");
        var b = member("SYN-M-084072", "Hiroshi", "Yarbrough", "M", 1948, "9095550167");
        assertThat(rule.evaluate(a, b).decision()).isEqualTo(MatchDecision.BORDERLINE);
    }

    @Test
    void sharedPhoneAloneNeverMerges() {
        var a = member("A", "Dolores", "Gutierrez", "F", 1966, "9095550182");
        var b = member("B", "William", "Jefferies", "F", 1962, "9095550182");
        assertThat(rule.evaluate(a, b).decision()).isEqualTo(MatchDecision.NO_MATCH);
    }

    @Test
    void unrelatedFirstNamesDoNotMerge() {
        var a = member("A", "Patricia", "Kowalczyk", "M", 1980, "9095550132");
        var b = member("B", "Desmond", "Kowalczyk", "M", 1980, "9095550132");
        assertThat(rule.evaluate(a, b).decision()).isEqualTo(MatchDecision.BORDERLINE);
    }

    private static CleanMember member(String key, String first, String last, String sex, int year, String phone) {
        return new CleanMember(key, first, last, NameNormalizer.matchKey(first), NameNormalizer.matchKey(last), sex,
                year, "en", phone, phone, "Alvarez R.", RiskLevel.LOW, List.of(), null, null, Consent.GRANTED,
                null, Instant.EPOCH, null, 1);
    }
}
