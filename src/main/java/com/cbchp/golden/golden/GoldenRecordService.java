package com.cbchp.golden.golden;

import com.cbchp.golden.domain.CleanMember;
import com.cbchp.golden.domain.GoldenRecord;
import com.cbchp.golden.store.ClaimRepository;
import com.cbchp.golden.store.ClusterRepository;
import com.cbchp.golden.store.GoldenRecordRepository;
import com.cbchp.golden.store.OutcomeRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;

/** Rebuilds a golden record from scratch out of its cluster's source rows. Same inputs, same result. */
@Service
public class GoldenRecordService {

    private final ClusterRepository clusters;
    private final MemberSnapshotService snapshots;
    private final ClaimRepository claims;
    private final OutcomeRepository outcomes;
    private final GoldenRecordRepository goldenRecords;
    private final GoldenRecordBuilder builder;

    public GoldenRecordService(ClusterRepository clusters, MemberSnapshotService snapshots, ClaimRepository claims,
                               OutcomeRepository outcomes, GoldenRecordRepository goldenRecords,
                               GoldenRecordBuilder builder) {
        this.clusters = clusters;
        this.snapshots = snapshots;
        this.claims = claims;
        this.outcomes = outcomes;
        this.goldenRecords = goldenRecords;
        this.builder = builder;
    }

    public void rebuild(String tenantId, String goldenId) {
        Set<String> memberKeys = clusters.memberKeys(tenantId, goldenId);
        if (memberKeys.isEmpty()) {
            goldenRecords.delete(tenantId, goldenId);
            return;
        }
        List<CleanMember> rows = snapshots.history(tenantId, memberKeys);
        GoldenRecord record = builder.build(tenantId, goldenId, rows,
                claims.findByMemberKeys(tenantId, memberKeys), outcomes.findByGoldenId(tenantId, goldenId));
        goldenRecords.save(record);
    }
}
