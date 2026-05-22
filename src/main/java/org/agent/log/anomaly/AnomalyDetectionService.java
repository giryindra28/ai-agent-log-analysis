package org.agent.log.anomaly;

import jakarta.enterprise.context.ApplicationScoped;
import org.agent.log.model.AlertSeverity;
import org.agent.log.model.AnomalyAlert;
import org.agent.log.model.ClassifiedLog;
import org.agent.log.model.LogCategory;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.stream.Collectors;

/**
 * Anomaly Detection Service.
 * Monitors classified logs for unusual patterns such as:
 * - High frequency of errors from a single service
 * - Repeated identical error messages
 * - Sudden spikes in error rate
 */
@ApplicationScoped
public class AnomalyDetectionService {

    private static final Logger LOG = Logger.getLogger(AnomalyDetectionService.class);

    @ConfigProperty(name = "agent.anomaly.error-threshold", defaultValue = "5")
    int errorThreshold;

    @ConfigProperty(name = "agent.anomaly.time-window-seconds", defaultValue = "60")
    long timeWindowSeconds;

    @ConfigProperty(name = "agent.anomaly.cooldown-minutes", defaultValue = "5")
    long cooldownMinutes;

    // Sliding window counters per service
    private final Map<String, SlidingWindowCounter> serviceCounters = new ConcurrentHashMap<>();

    // Track last alert time per service (cooldown)
    private final Map<String, Instant> lastAlertTime = new ConcurrentHashMap<>();

    // Active alerts
    private final Map<String, AnomalyAlert> activeAlerts = new ConcurrentHashMap<>();

    // Recent error log IDs per service for alert context
    private final Map<String, Deque<String>> recentErrorIds = new ConcurrentHashMap<>();

    /**
     * Analyze a classified log for anomalies.
     * @return an AnomalyAlert if an anomaly is detected, null otherwise
     */
    public AnomalyAlert analyze(ClassifiedLog classifiedLog) {
        if (classifiedLog.getClassifiedCategory() != LogCategory.ERROR) {
            return null; // Only track errors for anomaly detection
        }

        String serviceName = classifiedLog.getOriginalLog().getServiceName();
        if (serviceName == null) serviceName = "unknown";

        // Record the error event
        SlidingWindowCounter counter = serviceCounters.computeIfAbsent(
                serviceName, k -> new SlidingWindowCounter(timeWindowSeconds));
        counter.recordEvent();

        // Track recent error IDs
        Deque<String> errorIds = recentErrorIds.computeIfAbsent(
                serviceName, k -> new ConcurrentLinkedDeque<>());
        errorIds.addLast(classifiedLog.getOriginalLog().getId());
        while (errorIds.size() > 50) errorIds.pollFirst(); // Keep last 50

        int currentCount = counter.getCount();

        // Check if threshold is exceeded
        if (currentCount >= errorThreshold) {
            // Check cooldown
            Instant lastAlert = lastAlertTime.get(serviceName);
            if (lastAlert != null && Instant.now().isBefore(lastAlert.plusSeconds(cooldownMinutes * 60))) {
                LOG.debugf("Anomaly detected for %s but in cooldown period", serviceName);
                // Update existing alert count
                AnomalyAlert existing = activeAlerts.get(serviceName);
                if (existing != null) {
                    existing.setErrorCount(currentCount);
                }
                return null;
            }

            // Determine severity based on error count
            AlertSeverity severity;
            if (currentCount >= errorThreshold * 3) {
                severity = AlertSeverity.CRITICAL;
            } else if (currentCount >= errorThreshold * 2) {
                severity = AlertSeverity.HIGH;
            } else {
                severity = AlertSeverity.MEDIUM;
            }

            // Create alert
            String pattern = String.format("%d errors detected from service '%s' within %d seconds",
                    currentCount, serviceName, timeWindowSeconds);

            AnomalyAlert alert = new AnomalyAlert(serviceName, pattern, currentCount, timeWindowSeconds, severity);
            alert.setRelatedLogIds(new ArrayList<>(errorIds));

            activeAlerts.put(serviceName, alert);
            lastAlertTime.put(serviceName, Instant.now());

            LOG.warnf("ANOMALY ALERT: %s [Severity: %s]", pattern, severity);

            return alert;
        }

        return null;
    }

    /**
     * Get all currently active (unresolved) alerts.
     */
    public List<AnomalyAlert> getActiveAlerts() {
        // Auto-resolve alerts where errors have stopped
        activeAlerts.forEach((service, alert) -> {
            SlidingWindowCounter counter = serviceCounters.get(service);
            if (counter != null && counter.getCount() == 0) {
                alert.setResolved(true);
            }
        });

        return activeAlerts.values().stream()
                .sorted(Comparator.comparingInt(a -> a.getSeverity().getPriority()))
                .collect(Collectors.toList());
    }

    /**
     * Acknowledge an alert by its ID.
     */
    public boolean acknowledgeAlert(String alertId) {
        for (AnomalyAlert alert : activeAlerts.values()) {
            if (alert.getAlertId().equals(alertId)) {
                alert.setAcknowledged(true);
                return true;
            }
        }
        return false;
    }

    /**
     * Get error rate per minute across all services.
     */
    public double getErrorRatePerMinute() {
        int totalErrors = serviceCounters.values().stream()
                .mapToInt(SlidingWindowCounter::getCount)
                .sum();
        return totalErrors * (60.0 / timeWindowSeconds);
    }

    /**
     * Clear all alerts and counters (for testing).
     */
    public void reset() {
        serviceCounters.clear();
        lastAlertTime.clear();
        activeAlerts.clear();
        recentErrorIds.clear();
    }
}
