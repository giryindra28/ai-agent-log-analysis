package org.agent.log.model;

/**
 * Enum representing the severity levels for anomaly alerts.
 */
public enum AlertSeverity {
    CRITICAL(1, "Critical"),
    HIGH(2, "High"),
    MEDIUM(3, "Medium");

    private final int priority;
    private final String displayName;

    AlertSeverity(int priority, String displayName) {
        this.priority = priority;
        this.displayName = displayName;
    }

    public int getPriority() {
        return priority;
    }

    public String getDisplayName() {
        return displayName;
    }
}
