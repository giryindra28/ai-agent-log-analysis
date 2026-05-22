package org.agent.log.model;

import java.util.List;
import java.util.Map;

/**
 * Aggregated metrics for the monitoring dashboard.
 * Provides a snapshot of the current system state.
 */
public class DashboardMetrics {

    private long totalLogs;
    private long errorCount;
    private long warningCount;
    private long infoCount;
    private Map<String, Long> logsByService;
    private List<AnomalyAlert> activeAlerts;
    private double errorRatePerMinute;
    private long uptimeSeconds;

    public DashboardMetrics() {}

    // Getters and Setters
    public long getTotalLogs() { return totalLogs; }
    public void setTotalLogs(long totalLogs) { this.totalLogs = totalLogs; }

    public long getErrorCount() { return errorCount; }
    public void setErrorCount(long errorCount) { this.errorCount = errorCount; }

    public long getWarningCount() { return warningCount; }
    public void setWarningCount(long warningCount) { this.warningCount = warningCount; }

    public long getInfoCount() { return infoCount; }
    public void setInfoCount(long infoCount) { this.infoCount = infoCount; }

    public Map<String, Long> getLogsByService() { return logsByService; }
    public void setLogsByService(Map<String, Long> logsByService) { this.logsByService = logsByService; }

    public List<AnomalyAlert> getActiveAlerts() { return activeAlerts; }
    public void setActiveAlerts(List<AnomalyAlert> activeAlerts) { this.activeAlerts = activeAlerts; }

    public double getErrorRatePerMinute() { return errorRatePerMinute; }
    public void setErrorRatePerMinute(double errorRatePerMinute) { this.errorRatePerMinute = errorRatePerMinute; }

    public long getUptimeSeconds() { return uptimeSeconds; }
    public void setUptimeSeconds(long uptimeSeconds) { this.uptimeSeconds = uptimeSeconds; }
}
