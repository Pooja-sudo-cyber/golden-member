package com.cbchp.golden.store;

import com.cbchp.golden.domain.ClaimRecord;

import java.util.Collection;
import java.util.List;

/** Claims, unique on (tenant, memberKey, contentHash). */
public interface ClaimRepository {

    boolean insertIfAbsent(ClaimRecord claim);

    List<ClaimRecord> findByMemberKeys(String tenantId, Collection<String> memberKeys);

    long count(String tenantId);
}
