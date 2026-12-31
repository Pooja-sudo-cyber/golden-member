package com.cbchp.golden.store;

import com.cbchp.golden.domain.GoldenRecord;

import java.util.Collection;
import java.util.Optional;

public interface GoldenRecordRepository {

    void save(GoldenRecord record);

    void delete(String tenantId, String goldenId);

    Optional<GoldenRecord> findById(String tenantId, String goldenId);

    Collection<GoldenRecord> findAll(String tenantId);
}
