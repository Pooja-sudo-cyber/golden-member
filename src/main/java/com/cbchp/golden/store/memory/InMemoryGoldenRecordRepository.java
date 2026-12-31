package com.cbchp.golden.store.memory;

import com.cbchp.golden.domain.GoldenRecord;
import com.cbchp.golden.store.GoldenRecordRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Repository
public class InMemoryGoldenRecordRepository implements GoldenRecordRepository {

    private final Map<String, Map<String, GoldenRecord>> data = new ConcurrentHashMap<>();

    @Override
    public void save(GoldenRecord record) {
        map(record.tenantId()).put(record.goldenId(), record);
    }

    @Override
    public void delete(String tenantId, String goldenId) {
        map(tenantId).remove(goldenId);
    }

    @Override
    public Optional<GoldenRecord> findById(String tenantId, String goldenId) {
        return Optional.ofNullable(map(tenantId).get(goldenId));
    }

    @Override
    public Collection<GoldenRecord> findAll(String tenantId) {
        return List.copyOf(map(tenantId).values());
    }

    private Map<String, GoldenRecord> map(String tenantId) {
        return data.computeIfAbsent(tenantId, t -> new ConcurrentHashMap<>());
    }
}
