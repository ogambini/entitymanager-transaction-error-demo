package com.demo.entitymanager.service;

import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicLong;

@Component
public class MetricsStore {

    private final AtomicLong successCount = new AtomicLong(0);
    private final AtomicLong failureCount = new AtomicLong(0);
    private final AtomicLong totalRequests = new AtomicLong(0);

    // Keep last 50 errors for display
    private final CopyOnWriteArrayList<ErrorEntry> recentErrors = new CopyOnWriteArrayList<>();

    public void recordSuccess() {
        totalRequests.incrementAndGet();
        successCount.incrementAndGet();
    }

    public void recordFailure(String errorMessage, String thread) {
        totalRequests.incrementAndGet();
        failureCount.incrementAndGet();
        ErrorEntry entry = new ErrorEntry(
            Instant.now().toString(),
            thread,
            errorMessage
        );
        recentErrors.add(0, entry);
        if (recentErrors.size() > 50) {
            recentErrors.remove(recentErrors.size() - 1);
        }
    }

    public void reset() {
        successCount.set(0);
        failureCount.set(0);
        totalRequests.set(0);
        recentErrors.clear();
    }

    public long getSuccessCount()  { return successCount.get(); }
    public long getFailureCount()  { return failureCount.get(); }
    public long getTotalRequests() { return totalRequests.get(); }

    public List<ErrorEntry> getRecentErrors() {
        return new ArrayList<>(recentErrors);
    }

    public record ErrorEntry(String timestamp, String thread, String message) {}
}
