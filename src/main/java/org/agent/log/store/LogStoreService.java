package org.agent.log.store;

import jakarta.enterprise.context.ApplicationScoped;
import org.agent.log.model.ClassifiedLog;
import org.agent.log.model.DashboardMetrics;
import org.agent.log.model.LogCategory;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

/**
 * In-memory log store with circular buffer behavior.
 * Provides storage, querying, and metrics aggregation for classified logs.
 * Thread-safe for concurrent access from Kafka consumer and REST endpoints.
 */
@ApplicationScoped
public class LogStoreService {

    private static final Logger LOG = Logger.getLogger(LogStoreService.class);

    @ConfigProperty(name = "agent.store.max-entries", defaultValue = "10000")
    int maxEntries;

    private final Deque<ClassifiedLog> logs = new ConcurrentLinkedDeque<>();
    private final AtomicLong totalProcessed = new AtomicLong(0);
    private final Map<LogCategory, AtomicLong> categoryCounts = new ConcurrentHashMap<>();
    private final Map<String, AtomicLong> serviceCounts = new ConcurrentHashMap<>();
    private final Instant startTime = Instant.now();

    public LogStoreService() {
        for (LogCategory category : LogCategory.values()) {
            categoryCounts.put(category, new AtomicLong(0));
        }
    }

    /**
     * Store a classified log entry.
     */
    public void store(ClassifiedLog classifiedLog) {
        logs.addLast(classifiedLog);
        totalProcessed.incrementAndGet();

        // Update category counter
        categoryCounts.computeIfAbsent(classifiedLog.getClassifiedCategory(),
                k -> new AtomicLong(0)).incrementAndGet();

        // Update service counter
        String serviceName = classifiedLog.getOriginalLog().getServiceName();
        if (serviceName != null) {
            serviceCounts.computeIfAbsent(serviceName, k -> new AtomicLong(0)).incrementAndGet();
        }

        // Evict oldest entries if over capacity
        while (logs.size() > maxEntries) {
            logs.pollFirst();
        }
    }

    /**
     * Get the most recent log entries.
     */
    public List<ClassifiedLog> getRecentLogs(int limit) {
        return logs.stream()
                .sorted((a, b) -> b.getClassifiedAt().compareTo(a.getClassifiedAt()))
                .limit(limit)
                .collect(Collectors.toList());
    }

    /**
     * Get logs filtered by category.
     */
    public List<ClassifiedLog> getLogsByCategory(LogCategory category, int limit) {
        return logs.stream()
                .filter(log -> log.getClassifiedCategory() == category)
                .sorted((a, b) -> b.getClassifiedAt().compareTo(a.getClassifiedAt()))
                .limit(limit)
                .collect(Collectors.toList());
    }

    /**
     * Get logs filtered by service name.
     */
    public List<ClassifiedLog> getLogsByService(String serviceName, int limit) {
        return logs.stream()
                .filter(log -> serviceName.equals(log.getOriginalLog().getServiceName()))
                .sorted((a, b) -> b.getClassifiedAt().compareTo(a.getClassifiedAt()))
                .limit(limit)
                .collect(Collectors.toList());
    }

    /**
     * Build aggregated metrics for the dashboard.
     */
    public DashboardMetrics getMetrics() {
        DashboardMetrics metrics = new DashboardMetrics();
        metrics.setTotalLogs(totalProcessed.get());
        metrics.setErrorCount(categoryCounts.getOrDefault(LogCategory.ERROR, new AtomicLong(0)).get());
        metrics.setWarningCount(categoryCounts.getOrDefault(LogCategory.WARNING, new AtomicLong(0)).get());
        metrics.setInfoCount(categoryCounts.getOrDefault(LogCategory.INFO, new AtomicLong(0)).get());
        metrics.setLogsByService(
                serviceCounts.entrySet().stream()
                        .collect(Collectors.toMap(Map.Entry::getKey, e -> e.getValue().get()))
        );
        metrics.setUptimeSeconds(Instant.now().getEpochSecond() - startTime.getEpochSecond());
        return metrics;
    }

    /**
     * Get all unique service names.
     */
    public Set<String> getServiceNames() {
        return new HashSet<>(serviceCounts.keySet());
    }

    /**
     * Get total number of processed logs.
     */
    public long getTotalProcessed() {
        return totalProcessed.get();
    }
}
