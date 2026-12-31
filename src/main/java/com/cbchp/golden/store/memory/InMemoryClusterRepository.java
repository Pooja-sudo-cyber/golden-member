package com.cbchp.golden.store.memory;

import com.cbchp.golden.store.ClusterRepository;
import org.springframework.stereotype.Repository;

import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Repository
public class InMemoryClusterRepository implements ClusterRepository {

    private final Map<String, Map<String, String>> keyToGolden = new ConcurrentHashMap<>();
    private final Map<String, Set<String>> doNotMerge = new ConcurrentHashMap<>();
    private final Map<String, Set<String>> reviewPairs = new ConcurrentHashMap<>();

    @Override
    public Optional<String> goldenIdFor(String tenantId, String memberKey) {
        return Optional.ofNullable(map(tenantId).get(memberKey));
    }

    @Override
    public void assign(String tenantId, String memberKey, String goldenId) {
        map(tenantId).put(memberKey, goldenId);
    }

    @Override
    public Set<String> memberKeys(String tenantId, String goldenId) {
        Set<String> keys = new HashSet<>();
        map(tenantId).forEach((key, id) -> {
            if (id.equals(goldenId)) {
                keys.add(key);
            }
        });
        return keys;
    }

    @Override
    public long goldenCount(String tenantId) {
        return map(tenantId).values().stream().distinct().count();
    }

    @Override
    public void addDoNotMerge(String tenantId, String keyA, String keyB) {
        pairs(doNotMerge, tenantId).add(pairKey(keyA, keyB));
    }

    @Override
    public boolean isDoNotMerge(String tenantId, String keyA, String keyB) {
        return pairs(doNotMerge, tenantId).contains(pairKey(keyA, keyB));
    }

    @Override
    public void addReviewPair(String tenantId, String keyA, String keyB) {
        pairs(reviewPairs, tenantId).add(pairKey(keyA, keyB));
    }

    @Override
    public long reviewPairCount(String tenantId) {
        return pairs(reviewPairs, tenantId).size();
    }

    private Map<String, String> map(String tenantId) {
        return keyToGolden.computeIfAbsent(tenantId, t -> new ConcurrentHashMap<>());
    }

    private static Set<String> pairs(Map<String, Set<String>> store, String tenantId) {
        return store.computeIfAbsent(tenantId, t -> ConcurrentHashMap.newKeySet());
    }

    private static String pairKey(String a, String b) {
        return a.compareTo(b) <= 0 ? a + "|" + b : b + "|" + a;
    }
}
