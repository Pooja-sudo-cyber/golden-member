package com.cbchp.golden.matching;

import java.util.List;

/** @param matchedFields names of the fields that agreed (no values, so safe to store and show) */
public record MatchResult(MatchDecision decision, List<String> matchedFields) {
}
