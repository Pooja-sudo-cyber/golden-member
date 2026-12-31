package com.cbchp.golden.store;

import java.util.Optional;
import java.util.Set;

/** Which source keys belong to which golden record, plus the do-not-merge list and review pairs. */
public interface ClusterRepository {

    Optional<String> goldenIdFor(String tenantId, String memberKey);

    void assign(String tenantId, String memberKey, String goldenId);

    Set<String> memberKeys(String tenantId, String goldenId);

    long goldenCount(String tenantId);

    void addDoNotMerge(String tenantId, String keyA, String keyB);

    boolean isDoNotMerge(String tenantId, String keyA, String keyB);

    void addReviewPair(String tenantId, String keyA, String keyB);

    long reviewPairCount(String tenantId);
}
