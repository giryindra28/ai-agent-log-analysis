package org.agent.log.classifier;

import org.agent.log.model.LogCategory;

/**
 * Interface for log classification rules.
 * Each rule evaluates a log message and returns a classification result.
 */
public interface ClassificationRule {

    /**
     * Evaluate the log message and return a classification result.
     * @param message the log message to classify
     * @return the classification result, or null if this rule doesn't match
     */
    ClassificationResult evaluate(String message);

    /**
     * Get the priority of this rule (lower = higher priority).
     */
    int priority();

    /**
     * Result of a classification rule evaluation.
     */
    record ClassificationResult(LogCategory category, double confidence, String reason) {}
}
