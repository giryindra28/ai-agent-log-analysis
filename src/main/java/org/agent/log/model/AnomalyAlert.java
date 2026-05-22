package org.agent.log.model;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Represents an anomaly alert triggered when unusual patterns are detected.
 * For example, repeated errors from the same service within a short time window.
 */
public class AnomalyAlert {

    private String alertId;
    private String serviceName;
    private String pattern;
    private int errorCount;
    private long timeWindowSeconds;
    private List<String> relatedLogIds;
    private Instant detectedAt;
    private AlertSeverity severity;
    private boolean acknowledged;
    private boolean resolved;

    public AnomalyAlert() {
        this.alertId = UUID.randomUUID().toString();
        this.detectedAt = Instant.now();
        this.relatedLogIds = new ArrayList<>();
        this.acknowledged = false;
        this.resolved = false;
    }

    public AnomalyAlert(String serviceName, String pattern, int errorCount, long timeWindowSeconds, AlertSeverity severity) {
        this();
        this.serviceName = serviceName;
        this.pattern = pattern;
        this.errorCount = errorCount;
        this.timeWindowSeconds = timeWindowSeconds;
        this.severity = severity;
    }

    // Getters and Setters
    public String getAlertId() { return alertId; }
    public void setAlertId(String alertId) { this.alertId = alertId; }

    public String getServiceName() { return serviceName; }
    public void setServiceName(String serviceName) { this.serviceName = serviceName; }

    public String getPattern() { return pattern; }
    public void setPattern(String pattern) { this.pattern = pattern; }

    public int getErrorCount() { return errorCount; }
    public void setErrorCount(int errorCount) { this.errorCount = errorCount; }

    public long getTimeWindowSeconds() { return timeWindowSeconds; }
    public void setTimeWindowSeconds(long timeWindowSeconds) { this.timeWindowSeconds = timeWindowSeconds; }

    public List<String> getRelatedLogIds() { return relatedLogIds; }
    public void setRelatedLogIds(List<String> relatedLogIds) { this.relatedLogIds = relatedLogIds; }

    public Instant getDetectedAt() { return detectedAt; }
    public void setDetectedAt(Instant detectedAt) { this.detectedAt = detectedAt; }

    public AlertSeverity getSeverity() { return severity; }
    public void setSeverity(AlertSeverity severity) { this.severity = severity; }

    public boolean isAcknowledged() { return acknowledged; }
    public void setAcknowledged(boolean acknowledged) { this.acknowledged = acknowledged; }

    public boolean isResolved() { return resolved; }
    public void setResolved(boolean resolved) { this.resolved = resolved; }
}
