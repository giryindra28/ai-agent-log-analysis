package org.agent.log.classifier;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Named;
import org.agent.log.model.LogCategory;

import java.util.List;
import java.util.Map;

/**
 * Keyword-based classification rule.
 * Matches log messages against predefined keyword lists for each category.
 */
@ApplicationScoped
@Named("keywordRule")
public class KeywordClassificationRule implements ClassificationRule {

    private static final Map<LogCategory, List<String>> KEYWORD_MAP = Map.of(
            LogCategory.ERROR, List.of(
                    "exception", "error", "fatal", "critical", "fail", "failure",
                    "crash", "oom", "outofmemory", "nullpointer", "nullpointerexception",
                    "stacktrace", "stack trace", "aborted", "panic", "segfault",
                    "deadlock", "killed", "unhandled", "uncaught"
            ),
            LogCategory.WARNING, List.of(
                    "warn", "warning", "deprecated", "timeout", "timed out",
                    "retry", "retrying", "slow", "degraded", "high latency",
                    "disk space", "memory usage", "connection reset", "reconnect",
                    "circuit breaker", "fallback", "rate limit"
            ),
            LogCategory.INFO, List.of(
                    "info", "started", "completed", "success", "successful",
                    "healthy", "initialized", "ready", "listening", "connected",
                    "deployed", "registered", "loaded", "processed", "received"
            )
    );

    // Negation patterns to avoid false positives
    private static final List<String> NEGATION_PREFIXES = List.of(
            "no ", "not ", "without ", "zero ", "no_", "non-", "non_"
    );

    @Override
    public ClassificationResult evaluate(String message) {
        if (message == null || message.isBlank()) {
            return new ClassificationResult(LogCategory.INFO, 0.3, "Empty message defaulted to INFO");
        }

        String lowerMessage = message.toLowerCase();

        // Check each category in priority order: ERROR > WARNING > INFO
        for (LogCategory category : List.of(LogCategory.ERROR, LogCategory.WARNING, LogCategory.INFO)) {
            List<String> keywords = KEYWORD_MAP.get(category);
            int matchCount = 0;
            String matchedKeyword = null;

            for (String keyword : keywords) {
                int idx = lowerMessage.indexOf(keyword);
                if (idx >= 0) {
                    // Check for negation
                    boolean negated = false;
                    for (String neg : NEGATION_PREFIXES) {
                        if (idx >= neg.length() && lowerMessage.substring(idx - neg.length(), idx).equals(neg)) {
                            negated = true;
                            break;
                        }
                    }
                    if (!negated) {
                        matchCount++;
                        if (matchedKeyword == null) matchedKeyword = keyword;
                    }
                }
            }

            if (matchCount > 0) {
                double confidence = Math.min(0.5 + (matchCount * 0.15), 0.95);
                return new ClassificationResult(category, confidence,
                        "Keyword match: '" + matchedKeyword + "' (" + matchCount + " keywords matched)");
            }
        }

        return new ClassificationResult(LogCategory.INFO, 0.3, "No keyword matches, defaulted to INFO");
    }

    @Override
    public int priority() {
        return 20; // Medium priority
    }
}
