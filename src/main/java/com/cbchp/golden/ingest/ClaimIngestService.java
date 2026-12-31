package com.cbchp.golden.ingest;

import com.cbchp.golden.cleaning.TimestampParser;
import com.cbchp.golden.common.TenantLocks;
import com.cbchp.golden.domain.ClaimRecord;
import com.cbchp.golden.domain.IngestRun;
import com.cbchp.golden.golden.GoldenRecordService;
import com.cbchp.golden.store.ClaimRepository;
import com.cbchp.golden.store.ClusterRepository;
import com.cbchp.golden.store.IngestRunRepository;
import com.cbchp.golden.web.BadRequestException;
import com.fasterxml.jackson.databind.JsonNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;

/** Ingests recent claims. Claims sit alongside golden records and only flag gaps as possibly closed. */
@Service
public class ClaimIngestService {

    private static final Logger log = LoggerFactory.getLogger(ClaimIngestService.class);

    private final RecordValidator validator;
    private final ContentHasher hasher;
    private final ClaimRepository claims;
    private final ClusterRepository clusters;
    private final GoldenRecordService goldenRecords;
    private final IngestRunRepository runs;
    private final TenantLocks locks;
    private final Clock clock;

    public ClaimIngestService(RecordValidator validator, ContentHasher hasher, ClaimRepository claims,
                              ClusterRepository clusters, GoldenRecordService goldenRecords,
                              IngestRunRepository runs, TenantLocks locks, Clock clock) {
        this.validator = validator;
        this.hasher = hasher;
        this.claims = claims;
        this.clusters = clusters;
        this.goldenRecords = goldenRecords;
        this.runs = runs;
        this.locks = locks;
        this.clock = clock;
    }

    public IngestRun ingest(String tenantId, JsonNode export) {
        if (export == null || !export.isObject() || !export.path("data").isArray()) {
            throw new BadRequestException("Expected a claims export with a 'data' array");
        }
        return locks.withLock(tenantId, () -> {
            IngestRunRecorder run = new IngestRunRecorder(tenantId, "claims", clock.instant());
            Set<String> affectedGoldenIds = new TreeSet<>();

            for (JsonNode record : export.get("data")) {
                run.received();
                ValidationResult result = validator.validateClaim(record);
                if (!result.valid()) {
                    run.rejected(result.rejectReason());
                    continue;
                }
                run.unknownFields(result.unknownFields());

                String memberKey = record.get("member_key").asText().trim().toUpperCase(Locale.ROOT);
                ClaimRecord claim = new ClaimRecord(tenantId, memberKey,
                        record.get("code").asText().trim().toUpperCase(Locale.ROOT),
                        TimestampParser.toDate(record.get("service_date").asText()).orElseThrow(),
                        TimestampParser.toDate(record.path("received_date").asText(null)).orElse(null),
                        hasher.hash(record), run.runId());

                if (claims.insertIfAbsent(claim)) {
                    run.inserted();
                    clusters.goldenIdFor(tenantId, memberKey).ifPresent(affectedGoldenIds::add);
                } else {
                    run.duplicate();
                }
            }
            affectedGoldenIds.forEach(goldenId -> goldenRecords.rebuild(tenantId, goldenId));

            IngestRun summary = run.toRun();
            runs.save(summary);
            log.info("ingest completed runId={} kind=claims received={} inserted={} duplicates={} rejected={}",
                    summary.runId(), summary.received(), summary.inserted(), summary.duplicates(), summary.rejected());
            return summary;
        });
    }
}
