package com.cbchp.golden.ingest;

import com.cbchp.golden.cleaning.TimestampParser;
import com.cbchp.golden.common.TenantLocks;
import com.cbchp.golden.domain.IngestRun;
import com.cbchp.golden.domain.SourceRecord;
import com.cbchp.golden.golden.GoldenRecordService;
import com.cbchp.golden.matching.ClusterPlacementService;
import com.cbchp.golden.store.IngestRunRepository;
import com.cbchp.golden.store.SourceRecordRepository;
import com.cbchp.golden.web.BadRequestException;
import com.fasterxml.jackson.databind.JsonNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;

/**
 * Ingests one member export page: validate, hash, skip if seen, store raw, place into a cluster, rebuild golden.
 * Replaying the same page is a no-op.
 */
@Service
public class MemberIngestService {

    private static final Logger log = LoggerFactory.getLogger(MemberIngestService.class);

    private final RecordValidator validator;
    private final ContentHasher hasher;
    private final SourceRecordRepository sourceRecords;
    private final ClusterPlacementService placement;
    private final GoldenRecordService goldenRecords;
    private final IngestRunRepository runs;
    private final TenantLocks locks;
    private final Clock clock;

    public MemberIngestService(RecordValidator validator, ContentHasher hasher, SourceRecordRepository sourceRecords,
                               ClusterPlacementService placement, GoldenRecordService goldenRecords,
                               IngestRunRepository runs, TenantLocks locks, Clock clock) {
        this.validator = validator;
        this.hasher = hasher;
        this.sourceRecords = sourceRecords;
        this.placement = placement;
        this.goldenRecords = goldenRecords;
        this.runs = runs;
        this.locks = locks;
        this.clock = clock;
    }

    public IngestRun ingest(String tenantId, JsonNode page) {
        if (page == null || !page.isObject() || !page.path("data").isArray()) {
            throw new BadRequestException("Expected a member export page with a 'data' array");
        }
        LocalDate snapshotDate = TimestampParser.toDate(page.path("snapshot_date").asText(null)).orElse(null);

        return locks.withLock(tenantId, () -> {
            IngestRunRecorder run = new IngestRunRecorder(tenantId, "members", clock.instant());
            Set<String> newKeys = new LinkedHashSet<>();

            for (JsonNode record : page.get("data")) {
                run.received();
                ValidationResult result = validator.validateMember(record);
                if (!result.valid()) {
                    run.rejected(result.rejectReason());
                    continue;
                }
                run.unknownFields(result.unknownFields());

                String memberKey = record.get("member_key").asText().trim().toUpperCase(Locale.ROOT);
                SourceRecord source = new SourceRecord(tenantId, memberKey, hasher.hash(record), record.deepCopy(),
                        snapshotDate, run.runId(), sourceRecords.nextSequence(tenantId), clock.instant());

                if (sourceRecords.insertIfAbsent(source)) {
                    run.inserted();
                    newKeys.add(memberKey);
                } else {
                    run.duplicate();
                }
            }

            Set<String> affectedGoldenIds = new TreeSet<>();
            for (String memberKey : newKeys) {
                affectedGoldenIds.add(placement.place(tenantId, memberKey));
            }
            affectedGoldenIds.forEach(goldenId -> goldenRecords.rebuild(tenantId, goldenId));

            IngestRun summary = run.toRun();
            runs.save(summary);
            log.info("ingest completed runId={} kind=members received={} inserted={} duplicates={} rejected={} goldenRebuilt={}",
                    summary.runId(), summary.received(), summary.inserted(), summary.duplicates(),
                    summary.rejected(), affectedGoldenIds.size());
            return summary;
        });
    }
}
