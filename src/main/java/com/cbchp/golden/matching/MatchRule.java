package com.cbchp.golden.matching;

import com.cbchp.golden.cleaning.NicknameDictionary;
import com.cbchp.golden.domain.CleanMember;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Strict identity rule. A wrong merge is worse than a missed one.
 * <ul>
 *   <li>AUTO_MERGE: last name, birth year, sex and phone all equal, and first names equal or a known nickname pair.</li>
 *   <li>BORDERLINE: same last name and birth year, or same last name and phone, but not a full match.</li>
 *   <li>A shared phone alone is never enough.</li>
 * </ul>
 */
@Component
public class MatchRule {

    public static final String VERSION = "strict-v1+" + NicknameDictionary.VERSION;

    private final NicknameDictionary nicknames;

    public MatchRule(NicknameDictionary nicknames) {
        this.nicknames = nicknames;
    }

    public MatchResult evaluate(CleanMember a, CleanMember b) {
        boolean lastName = present(a.lastNameKey()) && Objects.equals(a.lastNameKey(), b.lastNameKey());
        boolean birthYear = a.birthYear() != null && Objects.equals(a.birthYear(), b.birthYear());
        boolean sex = present(a.sex()) && Objects.equals(a.sex(), b.sex());
        boolean phone = present(a.phoneDigits()) && Objects.equals(a.phoneDigits(), b.phoneDigits());
        boolean firstName = nicknames.sameFirstName(a.firstNameKey(), b.firstNameKey());

        List<String> matched = new ArrayList<>();
        if (lastName) matched.add("last_name");
        if (birthYear) matched.add("birth_year");
        if (sex) matched.add("sex");
        if (phone) matched.add("phone");
        if (firstName) matched.add(Objects.equals(a.firstNameKey(), b.firstNameKey()) ? "first_name" : "first_name_nickname");

        if (lastName && birthYear && sex && phone && firstName) {
            return new MatchResult(MatchDecision.AUTO_MERGE, List.copyOf(matched));
        }
        if (lastName && (birthYear || phone)) {
            return new MatchResult(MatchDecision.BORDERLINE, List.copyOf(matched));
        }
        return new MatchResult(MatchDecision.NO_MATCH, List.copyOf(matched));
    }

    private static boolean present(String value) {
        return value != null && !value.isEmpty();
    }
}
