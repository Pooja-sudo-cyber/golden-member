package com.cbchp.golden.store;

import com.cbchp.golden.domain.IngestRun;

import java.util.List;

public interface IngestRunRepository {

    void save(IngestRun run);

    /** Newest first. */
    List<IngestRun> findAll(String tenantId);
}
