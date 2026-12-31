package com.cbchp.golden.store.memory;

import com.cbchp.golden.domain.MergeDecision;
import com.cbchp.golden.store.MergeDecisionRepository;
import org.springframework.stereotype.Repository;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Repository
public class InMemoryMergeDecisionRepository implements MergeDecisionRepository {

    private final Map<String, Map<String, MergeDecision>> data = new ConcurrentHashMap<>();

    @Override
    public void save(MergeDecision decision) {
        map(decision.tenantId()).put(decision.mergeId(), decision);
    }

    @Override
    public Optional<MergeDecision> findById(String tenantId, String mergeId) {
        return Optional.ofNullable(map(tenantId).get(mergeId));
    }

    @Override
    public List<MergeDecision> findAll(String tenantId) {
        return map(tenantId).values().stream()
                .sorted(Comparator.comparing(MergeDecision::createdAt))
                .toList();
    }

    private Map<String, MergeDecision> map(String tenantId) {
        return data.computeIfAbsent(tenantId, t -> new ConcurrentHashMap<>());
    }
}
