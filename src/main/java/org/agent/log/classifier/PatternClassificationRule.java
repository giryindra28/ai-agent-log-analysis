package org.agent.log.classifier;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Named;
import org.agent.log.model.LogCategory;

import java.util.regex.Pattern;

/**
 * Pattern-based classification rule using regex.
 * Detects stack traces, HTTP error codes, and other structured patterns.
 */
@ApplicationScoped
@Named("patternRule")
public class PatternClassificationRule implements ClassificationRule {

    // Stack trace pattern: matches "at com.example.Class.method(File.java:42)"
    private static final Pattern STACK_TRACE_PATTERN =
            Pattern.compile("at\\s+[\\w.$]+\\([\\w]+\\.java:\\d+\\)", Pattern.CASE_INSENSITIVE);

    // Exception class pattern: matches "java.lang.NullPointerException"
    private static final Pattern EXCEPTION_PATTERN =
            Pattern.compile("[\\w.]*Exception[:\\s]", Pattern.CASE_INSENSITIVE);

    // HTTP 5xx error pattern
    private static final Pattern HTTP_5XX_PATTERN =
            Pattern.compile("\\b5\\d{2}\\b.*(?:error|internal|server|unavailable|gateway)", Pattern.CASE_INSENSITIVE);

    // HTTP 4xx warning pattern
    private static final Pattern HTTP_4XX_PATTERN =
            Pattern.compile("\\b4\\d{2}\\b.*(?:not found|forbidden|unauthorized|bad request|timeout)", Pattern.CASE_INSENSITIVE);

    // Connection error patterns
    private static final Pattern CONNECTION_ERROR_PATTERN =
            Pattern.compile("connection\\s+(refused|reset|timed out|closed)", Pattern.CASE_INSENSITIVE);

    // Log level pattern in message itself
    private static final Pattern LOG_LEVEL_ERROR_PATTERN =
            Pattern.compile("^\\[?\\s*(ERROR|FATAL|SEVERE)\\s*\\]?", Pattern.CASE_INSENSITIVE);

    private static final Pattern LOG_LEVEL_WARN_PATTERN =
            Pattern.compile("^\\[?\\s*(WARN|WARNING)\\s*\\]?", Pattern.CASE_INSENSITIVE);

    @Override
    public ClassificationResult evaluate(String message) {
        if (message == null || message.isBlank()) {
            return null;
        }

        // High confidence patterns (ERROR)
        if (STACK_TRACE_PATTERN.matcher(message).find()) {
            return new ClassificationResult(LogCategory.ERROR, 0.95, "Stack trace pattern detected");
        }
        if (EXCEPTION_PATTERN.matcher(message).find()) {
            return new ClassificationResult(LogCategory.ERROR, 0.90, "Exception class pattern detected");
        }
        if (HTTP_5XX_PATTERN.matcher(message).find()) {
            return new ClassificationResult(LogCategory.ERROR, 0.85, "HTTP 5xx error code detected");
        }
        if (CONNECTION_ERROR_PATTERN.matcher(message).find()) {
            return new ClassificationResult(LogCategory.ERROR, 0.85, "Connection error pattern detected");
        }
        if (LOG_LEVEL_ERROR_PATTERN.matcher(message).find()) {
            return new ClassificationResult(LogCategory.ERROR, 0.90, "ERROR/FATAL log level prefix detected");
        }

        // Medium confidence patterns (WARNING)
        if (HTTP_4XX_PATTERN.matcher(message).find()) {
            return new ClassificationResult(LogCategory.WARNING, 0.80, "HTTP 4xx warning code detected");
        }
        if (LOG_LEVEL_WARN_PATTERN.matcher(message).find()) {
            return new ClassificationResult(LogCategory.WARNING, 0.85, "WARN log level prefix detected");
        }

        return null; // No pattern matched
    }

    @Override
    public int priority() {
        return 10; // High priority (patterns are more specific)
    }
}
