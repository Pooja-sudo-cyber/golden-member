package com.cbchp.golden.ingest;

import com.cbchp.golden.domain.IngestRun;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

/** Mutable counter for one ingest call; produces an immutable {@link IngestRun}. */
final class IngestRunRecorder {

    private final String runId = UUID.randomUUID().toString();
    private final String tenantId;
    private final String kind;
    private final Instant startedAt;
    private int received;
    private int inserted;
    private int duplicates;
    private int rejected;
    private final Map<String, Integer> rejectReasons = new TreeMap<>();
    private final Map<String, Integer> unknownFields = new TreeMap<>();

    IngestRunRecorder(String tenantId, String kind, Instant startedAt) {
        this.tenantId = tenantId;
        this.kind = kind;
        this.startedAt = startedAt;
    }

    String runId() {
        return runId;
    }

    void received() {
        received++;
    }

    void inserted() {
        inserted++;
    }

    void duplicate() {
        duplicates++;
    }

    void rejected(String reason) {
        rejected++;
        rejectReasons.merge(reason, 1, Integer::sum);
    }

    void unknownFields(List<String> names) {
        names.forEach(name -> unknownFields.merge(name, 1, Integer::sum));
    }

    IngestRun toRun() {
        return new IngestRun(runId, tenantId, kind, startedAt, received, inserted, duplicates, rejected,
                Map.copyOf(rejectReasons), Map.copyOf(unknownFields));
    }
}
