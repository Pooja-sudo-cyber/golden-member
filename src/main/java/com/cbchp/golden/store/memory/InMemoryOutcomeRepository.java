package com.cbchp.golden.store.memory;

import com.cbchp.golden.domain.Outcome;
import com.cbchp.golden.store.OutcomeRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

@Repository
public class InMemoryOutcomeRepository implements OutcomeRepository {

    /** tenant -> goldenId -> outcomes */
    private final Map<String, Map<String, List<Outcome>>> data = new ConcurrentHashMap<>();

    @Override
    public void save(Outcome outcome) {
        list(outcome.tenantId(), outcome.goldenId()).add(outcome);
    }

    @Override
    public List<Outcome> findByGoldenId(String tenantId, String goldenId) {
        return List.copyOf(list(tenantId, goldenId));
    }

    @Override
    public void flagRecordedWhileMerged(String tenantId, String goldenId) {
        List<Outcome> outcomes = list(tenantId, goldenId);
        outcomes.replaceAll(Outcome::flagRecordedWhileMerged);
    }

    private List<Outcome> list(String tenantId, String goldenId) {
        return data.computeIfAbsent(tenantId, t -> new ConcurrentHashMap<>())
                .computeIfAbsent(goldenId, g -> new CopyOnWriteArrayList<>());
    }
}
