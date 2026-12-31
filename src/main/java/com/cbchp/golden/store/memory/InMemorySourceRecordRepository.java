package com.cbchp.golden.store.memory;

import com.cbchp.golden.domain.SourceRecord;
import com.cbchp.golden.store.SourceRecordRepository;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Repository
public class InMemorySourceRecordRepository implements SourceRecordRepository {

    /** tenant -> memberKey -> contentHash -> record */
    private final Map<String, Map<String, Map<String, SourceRecord>>> data = new ConcurrentHashMap<>();
    private final Map<String, AtomicLong> sequences = new ConcurrentHashMap<>();

    @Override
    public boolean insertIfAbsent(SourceRecord record) {
        return byKey(record.tenantId())
                .computeIfAbsent(record.memberKey(), k -> new ConcurrentHashMap<>())
                .putIfAbsent(record.contentHash(), record) == null;
    }

    @Override
    public List<SourceRecord> findByMemberKeys(String tenantId, Collection<String> memberKeys) {
        Map<String, Map<String, SourceRecord>> tenant = byKey(tenantId);
        List<SourceRecord> result = new ArrayList<>();
        for (String key : memberKeys) {
            Map<String, SourceRecord> rows = tenant.get(key);
            if (rows != null) {
                result.addAll(rows.values());
            }
        }
        return result;
    }

    @Override
    public Set<String> memberKeys(String tenantId) {
        return Set.copyOf(byKey(tenantId).keySet());
    }

    @Override
    public long nextSequence(String tenantId) {
        return sequences.computeIfAbsent(tenantId, t -> new AtomicLong()).incrementAndGet();
    }

    @Override
    public long count(String tenantId) {
        return byKey(tenantId).values().stream().mapToLong(Map::size).sum();
    }

    private Map<String, Map<String, SourceRecord>> byKey(String tenantId) {
        return data.computeIfAbsent(tenantId, t -> new ConcurrentHashMap<>());
    }
}
