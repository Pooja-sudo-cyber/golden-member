package com.cbchp.golden.cleaning;

import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Fixed, versioned list of first-name variants. Only names in the same group count as the same first name.
 * Deliberately small: a missing pair leaves two records unmerged, which is the safe failure.
 */
@Component
public class NicknameDictionary {

    public static final String VERSION = "nicknames-v1";

    private static final List<List<String>> GROUPS = List.of(
            List.of("raymond", "ray"),
            List.of("elizabeth", "liz", "beth", "betty", "eliza"),
            List.of("margaret", "peggy", "maggie", "meg"),
            List.of("william", "bill", "will", "billy"),
            List.of("robert", "bob", "rob", "bobby"),
            List.of("katherine", "kate", "kathy", "katie"),
            List.of("patricia", "pat", "patty", "trish"),
            List.of("jonathan", "jon", "jonny"),
            List.of("harold", "harry", "hal"),
            List.of("walter", "walt"),
            List.of("stanley", "stan"),
            List.of("clifford", "cliff"),
            List.of("vernon", "vern"),
            List.of("dolores", "lola"),
            List.of("lucia", "lucy"));

    private final Map<String, Integer> groupOf = new HashMap<>();

    public NicknameDictionary() {
        for (int i = 0; i < GROUPS.size(); i++) {
            for (String name : GROUPS.get(i)) {
                groupOf.put(name, i);
            }
        }
    }

    /** @param a first-name match key; @param b first-name match key */
    public boolean sameFirstName(String a, String b) {
        if (a == null || b == null) {
            return false;
        }
        if (a.equals(b)) {
            return true;
        }
        Integer groupA = groupOf.get(a);
        return groupA != null && Objects.equals(groupA, groupOf.get(b));
    }
}
