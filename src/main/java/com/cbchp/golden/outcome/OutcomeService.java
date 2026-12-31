package com.cbchp.golden.outcome;

import com.cbchp.golden.common.TenantLocks;
import com.cbchp.golden.domain.Outcome;
import com.cbchp.golden.golden.GoldenRecordService;
import com.cbchp.golden.query.MemberQueryService;
import com.cbchp.golden.security.CallerContext;
import com.cbchp.golden.store.OutcomeRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

/** Persists an outreach outcome and refreshes the member's last contact if the outcome is newer. */
@Service
public class OutcomeService {

    private static final Logger log = LoggerFactory.getLogger(OutcomeService.class);

    private final MemberQueryService queries;
    private final OutcomeRepository outcomes;
    private final GoldenRecordService goldenRecords;
    private final TenantLocks locks;
    private final Clock clock;

    public OutcomeService(MemberQueryService queries, OutcomeRepository outcomes, GoldenRecordService goldenRecords,
                          TenantLocks locks, Clock clock) {
        this.queries = queries;
        this.outcomes = outcomes;
        this.goldenRecords = goldenRecords;
        this.locks = locks;
        this.clock = clock;
    }

    public Outcome record(CallerContext caller, String goldenId, OutcomeRequest request) {
        return locks.withLock(caller.tenantId(), () -> {
            queries.visibleRecord(caller, goldenId);   // 404 unless the caller may act on this member
            Instant now = clock.instant();
            Instant contactedAt = request.contactedAt() == null ? now : request.contactedAt().toInstant();
            Outcome outcome = new Outcome(UUID.randomUUID().toString(), caller.tenantId(), goldenId,
                    request.result(), contactedAt, now, false);
            outcomes.save(outcome);
            goldenRecords.rebuild(caller.tenantId(), goldenId);
            log.info("outcome recorded outcomeId={} goldenId={} result={}", outcome.outcomeId(), goldenId,
                    outcome.result().value());
            return outcome;
        });
    }
}
