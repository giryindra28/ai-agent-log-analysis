package org.agent.log.model;

/**
 * Enum representing the classification categories for log entries.
 * Used by the NLP classifier to categorize log messages.
 */
public enum LogCategory {
    ERROR("Error", "#ef4444"),
    WARNING("Warning", "#f59e0b"),
    INFO("Info", "#22c55e");

    private final String displayName;
    private final String color;

    LogCategory(String displayName, String color) {
        this.displayName = displayName;
        this.color = color;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getColor() {
        return color;
    }
}
