package com.cbchp.golden.admin;

import com.cbchp.golden.domain.IngestRun;
import com.cbchp.golden.domain.MergeDecision;
import com.cbchp.golden.store.ClaimRepository;
import com.cbchp.golden.store.ClusterRepository;
import com.cbchp.golden.store.IngestRunRepository;
import com.cbchp.golden.store.MergeDecisionRepository;
import com.cbchp.golden.store.SourceRecordRepository;
import org.springframework.stereotype.Service;

import java.util.List;

/** Aggregates counts for the admin status view. IDs and counts only. */
@Service
public class StatusService {

    private final SourceRecordRepository sourceRecords;
    private final ClusterRepository clusters;
    private final ClaimRepository claims;
    private final MergeDecisionRepository merges;
    private final IngestRunRepository runs;

    public StatusService(SourceRecordRepository sourceRecords, ClusterRepository clusters, ClaimRepository claims,
                         MergeDecisionRepository merges, IngestRunRepository runs) {
        this.sourceRecords = sourceRecords;
        this.clusters = clusters;
        this.claims = claims;
        this.merges = merges;
        this.runs = runs;
    }

    public Status status(String tenantId) {
        return new Status(tenantId, sourceRecords.count(tenantId), clusters.goldenCount(tenantId),
                claims.count(tenantId), clusters.reviewPairCount(tenantId), merges.findAll(tenantId),
                runs.findAll(tenantId));
    }

    public record Status(String tenantId, long sourceRecords, long goldenRecords, long claims, long reviewPairs,
                         List<MergeDecision> merges, List<IngestRun> runs) {
    }
}
