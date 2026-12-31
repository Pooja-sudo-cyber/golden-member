package com.cbchp.golden.store;

import com.cbchp.golden.domain.Outcome;

import java.util.List;

public interface OutcomeRepository {

    void save(Outcome outcome);

    List<Outcome> findByGoldenId(String tenantId, String goldenId);

    void flagRecordedWhileMerged(String tenantId, String goldenId);
}
