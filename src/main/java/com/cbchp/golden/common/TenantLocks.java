package com.cbchp.golden.common;

import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Supplier;

/**
 * Serialises writes per tenant (ingest, undo, outcomes) so a merge never sees half-applied data.
 * Different tenants never block each other.
 */
@Component
public class TenantLocks {

    private final Map<String, ReentrantLock> locks = new ConcurrentHashMap<>();

    public <T> T withLock(String tenantId, Supplier<T> action) {
        ReentrantLock lock = locks.computeIfAbsent(tenantId, t -> new ReentrantLock());
        lock.lock();
        try {
            return action.get();
        } finally {
            lock.unlock();
        }
    }
}
