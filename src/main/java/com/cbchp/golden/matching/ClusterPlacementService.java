package com.cbchp.golden.matching;

import com.cbchp.golden.domain.CleanMember;
import com.cbchp.golden.domain.MergeDecision;
import com.cbchp.golden.domain.MergeStatus;
import com.cbchp.golden.golden.MemberSnapshotService;
import com.cbchp.golden.store.ClusterRepository;
import com.cbchp.golden.store.MergeDecisionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;

/**
 * Decides which golden record a newly seen member key belongs to. Runs inside the tenant lock.
 * Every automatic merge writes a {@link MergeDecision}; do-not-merge pairs (from undo) are always respected.
 */
@Service
public class ClusterPlacementService {

    private static final Logger log = LoggerFactory.getLogger(ClusterPlacementService.class);

    private final ClusterRepository clusters;
    private final MergeDecisionRepository mergeDecisions;
    private final MemberSnapshotService snapshots;
    private final MatchRule matchRule;
    private final Clock clock;

    public ClusterPlacementService(ClusterRepository clusters, MergeDecisionRepository mergeDecisions,
                                   MemberSnapshotService snapshots, MatchRule matchRule, Clock clock) {
        this.clusters = clusters;
        this.mergeDecisions = mergeDecisions;
        this.snapshots = snapshots;
        this.matchRule = matchRule;
        this.clock = clock;
    }

    /** @return the golden ID the key now belongs to */
    public String place(String tenantId, String memberKey) {
        Optional<String> existing = clusters.goldenIdFor(tenantId, memberKey);
        if (existing.isPresent()) {
            return existing.get();   // known key: a newer version of the same source record
        }
        CleanMember candidate = snapshots.latest(tenantId, memberKey).orElseThrow();

        // Sorted for deterministic results regardless of arrival order.
        for (String otherKey : new TreeSet<>(snapshots.knownKeys(tenantId))) {
            if (otherKey.equals(memberKey)) {
                continue;
            }
            Optional<String> otherGolden = clusters.goldenIdFor(tenantId, otherKey);
            Optional<CleanMember> other = snapshots.latest(tenantId, otherKey);
            if (otherGolden.isEmpty() || other.isEmpty()) {
                continue;
            }
            MatchResult result = matchRule.evaluate(candidate, other.get());
            if (result.decision() == MatchDecision.AUTO_MERGE && !blocked(tenantId, memberKey, otherGolden.get())) {
                clusters.assign(tenantId, memberKey, otherGolden.get());
                MergeDecision decision = new MergeDecision(UUID.randomUUID().toString(), tenantId, otherGolden.get(),
                        List.copyOf(new TreeSet<>(Set.of(memberKey, otherKey))), MatchRule.VERSION,
                        result.matchedFields(), MergeStatus.ACTIVE, clock.instant(), null, null);
                mergeDecisions.save(decision);
                log.info("merge created mergeId={} goldenId={} rule={}", decision.mergeId(), decision.goldenId(),
                        decision.ruleVersion());
                return otherGolden.get();
            }
            if (result.decision() == MatchDecision.BORDERLINE) {
                clusters.addReviewPair(tenantId, memberKey, otherKey);
            }
        }

        String goldenId = UUID.randomUUID().toString();
        clusters.assign(tenantId, memberKey, goldenId);
        return goldenId;
    }

    /** True if the key was split from any member of the target cluster by an earlier undo. */
    private boolean blocked(String tenantId, String memberKey, String goldenId) {
        return clusters.memberKeys(tenantId, goldenId).stream()
                .anyMatch(key -> clusters.isDoNotMerge(tenantId, memberKey, key));
    }
}
