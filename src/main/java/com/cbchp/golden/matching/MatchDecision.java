package com.cbchp.golden.matching;

public enum MatchDecision {
    /** Every identity field agrees: merge automatically. */
    AUTO_MERGE,
    /** Looks related but not certain: never merged, counted for human review. */
    BORDERLINE,
    NO_MATCH
}
