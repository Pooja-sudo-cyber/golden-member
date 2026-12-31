package com.cbchp.golden.store;

import com.cbchp.golden.domain.MergeDecision;

import java.util.List;
import java.util.Optional;

public interface MergeDecisionRepository {

    void save(MergeDecision decision);

    Optional<MergeDecision> findById(String tenantId, String mergeId);

    List<MergeDecision> findAll(String tenantId);
}
