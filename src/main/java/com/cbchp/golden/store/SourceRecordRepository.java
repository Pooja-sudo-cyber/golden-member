package com.cbchp.golden.store;

import com.cbchp.golden.domain.SourceRecord;

import java.util.Collection;
import java.util.List;
import java.util.Set;

/** Immutable raw member records. Unique on (tenant, memberKey, contentHash). */
public interface SourceRecordRepository {

    /** @return {@code true} if stored, {@code false} if the same record was already present (replay). */
    boolean insertIfAbsent(SourceRecord record);

    List<SourceRecord> findByMemberKeys(String tenantId, Collection<String> memberKeys);

    Set<String> memberKeys(String tenantId);

    long nextSequence(String tenantId);

    long count(String tenantId);
}
