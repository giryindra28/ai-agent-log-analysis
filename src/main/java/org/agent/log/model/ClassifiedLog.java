package org.agent.log.model;

import java.time.Instant;

/**
 * Represents a log entry after NLP classification.
 * Contains the original log, assigned category, and classification metadata.
 */
public class ClassifiedLog {

    private LogEntry originalLog;
    private LogCategory classifiedCategory;
    private double confidenceScore;
    private String classificationReason;
    private Instant classifiedAt;

    public ClassifiedLog() {
        this.classifiedAt = Instant.now();
    }

    public ClassifiedLog(LogEntry originalLog, LogCategory category, double confidence, String reason) {
        this();
        this.originalLog = originalLog;
        this.classifiedCategory = category;
        this.confidenceScore = confidence;
        this.classificationReason = reason;
    }

    // Getters and Setters
    public LogEntry getOriginalLog() { return originalLog; }
    public void setOriginalLog(LogEntry originalLog) { this.originalLog = originalLog; }

    public LogCategory getClassifiedCategory() { return classifiedCategory; }
    public void setClassifiedCategory(LogCategory classifiedCategory) { this.classifiedCategory = classifiedCategory; }

    public double getConfidenceScore() { return confidenceScore; }
    public void setConfidenceScore(double confidenceScore) { this.confidenceScore = confidenceScore; }

    public String getClassificationReason() { return classificationReason; }
    public void setClassificationReason(String classificationReason) { this.classificationReason = classificationReason; }

    public Instant getClassifiedAt() { return classifiedAt; }
    public void setClassifiedAt(Instant classifiedAt) { this.classifiedAt = classifiedAt; }
}
