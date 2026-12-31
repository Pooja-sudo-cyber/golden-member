package com.cbchp.golden.merge;

import com.cbchp.golden.common.TenantLocks;
import com.cbchp.golden.domain.MergeDecision;
import com.cbchp.golden.domain.MergeStatus;
import com.cbchp.golden.golden.GoldenRecordService;
import com.cbchp.golden.store.ClusterRepository;
import com.cbchp.golden.store.MergeDecisionRepository;
import com.cbchp.golden.store.OutcomeRepository;
import com.cbchp.golden.web.NotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.util.List;
import java.util.UUID;

/**
 * Reverses a merge. Source rows are never changed, so each side is rebuilt from its own rows.
 * <ol>
 *   <li>Mark the decision reversed (kept for audit).</li>
 *   <li>Add a do-not-merge pair so replays and later ingests never re-merge.</li>
 *   <li>Move the later member key to a new golden ID; the earliest key keeps the original ID.</li>
 *   <li>Flag outcomes saved while merged for review; never copy them to the other person.</li>
 *   <li>Rebuild both golden records.</li>
 * </ol>
 * Undoing an already reversed merge is a no-op.
 */
@Service
public class MergeService {

    private static final Logger log = LoggerFactory.getLogger(MergeService.class);

    private final MergeDecisionRepository decisions;
    private final ClusterRepository clusters;
    private final OutcomeRepository outcomes;
    private final GoldenRecordService goldenRecords;
    private final TenantLocks locks;
    private final Clock clock;

    public MergeService(MergeDecisionRepository decisions, ClusterRepository clusters, OutcomeRepository outcomes,
                        GoldenRecordService goldenRecords, TenantLocks locks, Clock clock) {
        this.decisions = decisions;
        this.clusters = clusters;
        this.outcomes = outcomes;
        this.goldenRecords = goldenRecords;
        this.locks = locks;
        this.clock = clock;
    }

    public UndoResult undo(String tenantId, String mergeId, String actor) {
        return locks.withLock(tenantId, () -> {
            MergeDecision decision = decisions.findById(tenantId, mergeId)
                    .orElseThrow(() -> new NotFoundException("Merge not found"));
            List<String> keys = decision.memberKeys();
            String keeperKey = keys.get(0);
            String moverKey = keys.get(keys.size() - 1);

            if (decision.status() == MergeStatus.REVERSED) {
                return new UndoResult(mergeId, decision.status(), decision.goldenId(),
                        clusters.goldenIdFor(tenantId, moverKey).orElse(null));
            }

            decisions.save(decision.reverse(clock.instant(), actor));
            clusters.addDoNotMerge(tenantId, keeperKey, moverKey);
            outcomes.flagRecordedWhileMerged(tenantId, decision.goldenId());

            String newGoldenId = UUID.randomUUID().toString();
            clusters.assign(tenantId, moverKey, newGoldenId);
            goldenRecords.rebuild(tenantId, decision.goldenId());
            goldenRecords.rebuild(tenantId, newGoldenId);

            log.info("merge reversed mergeId={} keptGoldenId={} newGoldenId={}", mergeId, decision.goldenId(),
                    newGoldenId);
            return new UndoResult(mergeId, MergeStatus.REVERSED, decision.goldenId(), newGoldenId);
        });
    }

    /** IDs only; no member data. */
    public record UndoResult(String mergeId, MergeStatus status, String keptGoldenId, String newGoldenId) {
    }
}
