package com.cbchp.golden.store.memory;

import com.cbchp.golden.domain.IngestRun;
import com.cbchp.golden.store.IngestRunRepository;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

@Repository
public class InMemoryIngestRunRepository implements IngestRunRepository {

    private final Map<String, List<IngestRun>> data = new ConcurrentHashMap<>();

    @Override
    public void save(IngestRun run) {
        data.computeIfAbsent(run.tenantId(), t -> new CopyOnWriteArrayList<>()).add(run);
    }

    @Override
    public List<IngestRun> findAll(String tenantId) {
        List<IngestRun> runs = new ArrayList<>(data.getOrDefault(tenantId, List.of()));
        Collections.reverse(runs);
        return runs;
    }
}
