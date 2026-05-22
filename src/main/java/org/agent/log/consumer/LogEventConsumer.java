package org.agent.log.consumer;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.agent.log.anomaly.AnomalyDetectionService;
import org.agent.log.classifier.LogClassifierService;
import org.agent.log.model.AnomalyAlert;
import org.agent.log.model.ClassifiedLog;
import org.agent.log.model.LogEntry;
import org.agent.log.resource.DashboardResource;
import org.agent.log.store.LogStoreService;
import org.eclipse.microprofile.reactive.messaging.Incoming;
import org.jboss.logging.Logger;

import java.util.concurrent.CompletionStage;
import java.util.concurrent.CompletableFuture;

/**
 * Kafka consumer for log events.
 * Implements the main processing pipeline:
 * 1. Receive log entry from Kafka
 * 2. Classify using NLP engine
 * 3. Store classified log
 * 4. Check for anomalies
 * 5. Broadcast to dashboard via SSE
 */
@ApplicationScoped
public class LogEventConsumer {

    private static final Logger LOG = Logger.getLogger(LogEventConsumer.class);

    @Inject
    LogClassifierService classifierService;

    @Inject
    LogStoreService logStoreService;

    @Inject
    AnomalyDetectionService anomalyDetectionService;

    @Inject
    DashboardResource dashboardResource;

    @Incoming("log-events")
    public CompletionStage<Void> consume(LogEntry logEntry) {
        return CompletableFuture.runAsync(() -> {
            try {
                LOG.debugf("Received log entry: %s", logEntry);

                // Step 1: Classify the log using NLP
                ClassifiedLog classifiedLog = classifierService.classify(logEntry);

                // Step 2: Store the classified log
                logStoreService.store(classifiedLog);

                // Step 3: Check for anomalies
                AnomalyAlert alert = anomalyDetectionService.analyze(classifiedLog);

                // Step 4: Broadcast to dashboard SSE
                dashboardResource.broadcastLog(classifiedLog);

                if (alert != null) {
                    dashboardResource.broadcastAlert(alert);
                    LOG.warnf("Anomaly alert triggered: %s", alert.getPattern());
                }

                LOG.infof("Processed log [%s] -> %s (confidence: %.2f)",
                        logEntry.getServiceName(),
                        classifiedLog.getClassifiedCategory(),
                        classifiedLog.getConfidenceScore());

            } catch (Exception e) {
                LOG.errorf(e, "Error processing log entry: %s", logEntry);
            }
        });
    }
}
