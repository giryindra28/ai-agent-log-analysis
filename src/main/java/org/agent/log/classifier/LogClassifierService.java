package org.agent.log.classifier;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;
import org.agent.log.model.ClassifiedLog;
import org.agent.log.model.LogCategory;
import org.agent.log.model.LogEntry;
import org.jboss.logging.Logger;

import java.util.Comparator;
import java.util.List;
import java.util.stream.StreamSupport;

/**
 * NLP Log Classifier Service.
 * Applies multiple classification rules to determine the category of a log entry.
 * Rules are evaluated in priority order; the highest-confidence result wins.
 */
@ApplicationScoped
public class LogClassifierService {

    private static final Logger LOG = Logger.getLogger(LogClassifierService.class);

    @Inject
    Instance<ClassificationRule> classificationRules;

    /**
     * Classify a log entry using the NLP rule engine.
     * @param logEntry the raw log entry to classify
     * @return the classified log with category, confidence, and reason
     */
    public ClassifiedLog classify(LogEntry logEntry) {
        String message = buildClassificationInput(logEntry);

        // Collect all rule results, sorted by priority
        List<ClassificationRule.ClassificationResult> results = StreamSupport
                .stream(classificationRules.spliterator(), false)
                .sorted(Comparator.comparingInt(ClassificationRule::priority))
                .map(rule -> rule.evaluate(message))
                .filter(result -> result != null)
                .toList();

        // Pick the result with highest confidence
        ClassificationRule.ClassificationResult best = results.stream()
                .max(Comparator.comparingDouble(ClassificationRule.ClassificationResult::confidence))
                .orElse(new ClassificationRule.ClassificationResult(
                        LogCategory.INFO, 0.3, "No rules matched, defaulted to INFO"));

        // Also consider the original log level as a hint
        ClassificationRule.ClassificationResult levelHint = classifyByOriginalLevel(logEntry.getLevel());
        if (levelHint != null && levelHint.confidence() > best.confidence()) {
            best = levelHint;
        }

        ClassifiedLog classified = new ClassifiedLog(
                logEntry,
                best.category(),
                best.confidence(),
                best.reason()
        );

        LOG.debugf("Classified log [%s] as %s (confidence: %.2f) - %s",
                logEntry.getId(), best.category(), best.confidence(), best.reason());

        return classified;
    }

    /**
     * Build the full text input for classification by combining relevant fields.
     */
    private String buildClassificationInput(LogEntry logEntry) {
        StringBuilder sb = new StringBuilder();
        if (logEntry.getMessage() != null) {
            sb.append(logEntry.getMessage());
        }
        if (logEntry.getStackTrace() != null && !logEntry.getStackTrace().isBlank()) {
            sb.append(" ").append(logEntry.getStackTrace());
        }
        return sb.toString();
    }

    /**
     * Use the original log level from the source service as a classification hint.
     */
    private ClassificationRule.ClassificationResult classifyByOriginalLevel(String level) {
        if (level == null || level.isBlank()) return null;

        return switch (level.toUpperCase().trim()) {
            case "ERROR", "FATAL", "SEVERE" ->
                    new ClassificationRule.ClassificationResult(LogCategory.ERROR, 0.80, "Original log level: " + level);
            case "WARN", "WARNING" ->
                    new ClassificationRule.ClassificationResult(LogCategory.WARNING, 0.75, "Original log level: " + level);
            case "INFO", "DEBUG", "TRACE", "FINE", "FINER", "FINEST" ->
                    new ClassificationRule.ClassificationResult(LogCategory.INFO, 0.70, "Original log level: " + level);
            default -> null;
        };
    }
}
