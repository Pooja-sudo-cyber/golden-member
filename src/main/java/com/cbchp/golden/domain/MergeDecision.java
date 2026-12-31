package com.cbchp.golden.domain;

import java.time.Instant;
import java.util.List;

/**
 * Why two source keys were merged. Kept forever; undo only changes {@code status}.
 *
 * @param memberKeys the existing key that matched and the newly placed key, sorted
 */
public record MergeDecision(
        String mergeId,
        String tenantId,
        String goldenId,
        List<String> memberKeys,
        String ruleVersion,
        List<String> matchedFields,
        MergeStatus status,
        Instant createdAt,
        Instant reversedAt,
        String reversedBy) {

    public MergeDecision reverse(Instant when, String by) {
        return new MergeDecision(mergeId, tenantId, goldenId, memberKeys, ruleVersion, matchedFields,
                MergeStatus.REVERSED, createdAt, when, by);
    }
}
