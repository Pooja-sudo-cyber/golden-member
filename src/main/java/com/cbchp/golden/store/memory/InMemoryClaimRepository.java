package com.cbchp.golden.store.memory;

import com.cbchp.golden.domain.ClaimRecord;
import com.cbchp.golden.store.ClaimRepository;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Repository
public class InMemoryClaimRepository implements ClaimRepository {

    /** tenant -> memberKey -> contentHash -> claim */
    private final Map<String, Map<String, Map<String, ClaimRecord>>> data = new ConcurrentHashMap<>();

    @Override
    public boolean insertIfAbsent(ClaimRecord claim) {
        return map(claim.tenantId())
                .computeIfAbsent(claim.memberKey(), k -> new ConcurrentHashMap<>())
                .putIfAbsent(claim.contentHash(), claim) == null;
    }

    @Override
    public List<ClaimRecord> findByMemberKeys(String tenantId, Collection<String> memberKeys) {
        List<ClaimRecord> result = new ArrayList<>();
        Map<String, Map<String, ClaimRecord>> tenant = map(tenantId);
        for (String key : memberKeys) {
            Map<String, ClaimRecord> rows = tenant.get(key);
            if (rows != null) {
                result.addAll(rows.values());
            }
        }
        return result;
    }

    @Override
    public long count(String tenantId) {
        return map(tenantId).values().stream().mapToLong(Map::size).sum();
    }

    private Map<String, Map<String, ClaimRecord>> map(String tenantId) {
        return data.computeIfAbsent(tenantId, t -> new ConcurrentHashMap<>());
    }
}
