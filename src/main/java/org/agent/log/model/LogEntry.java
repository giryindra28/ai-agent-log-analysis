package org.agent.log.model;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * Represents a raw log entry received from a microservice via Kafka.
 * This is the input model before NLP classification.
 */
public class LogEntry {

    private String id;
    private String serviceName;
    private Instant timestamp;
    private String level;
    private String message;
    private String stackTrace;
    private Map<String, String> metadata;

    public LogEntry() {
        this.id = UUID.randomUUID().toString();
        this.timestamp = Instant.now();
    }

    public LogEntry(String serviceName, String level, String message) {
        this();
        this.serviceName = serviceName;
        this.level = level;
        this.message = message;
    }

    // Getters and Setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getServiceName() { return serviceName; }
    public void setServiceName(String serviceName) { this.serviceName = serviceName; }

    public Instant getTimestamp() { return timestamp; }
    public void setTimestamp(Instant timestamp) { this.timestamp = timestamp; }

    public String getLevel() { return level; }
    public void setLevel(String level) { this.level = level; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public String getStackTrace() { return stackTrace; }
    public void setStackTrace(String stackTrace) { this.stackTrace = stackTrace; }

    public Map<String, String> getMetadata() { return metadata; }
    public void setMetadata(Map<String, String> metadata) { this.metadata = metadata; }

    @Override
    public String toString() {
        return "LogEntry{" +
                "id='" + id + '\'' +
                ", serviceName='" + serviceName + '\'' +
                ", level='" + level + '\'' +
                ", message='" + message + '\'' +
                '}';
    }
}
