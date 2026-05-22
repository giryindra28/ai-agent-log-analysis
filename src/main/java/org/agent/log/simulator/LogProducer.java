package org.agent.log.simulator;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.agent.log.model.LogEntry;
import org.eclipse.microprofile.reactive.messaging.Channel;
import org.eclipse.microprofile.reactive.messaging.Emitter;
import org.jboss.logging.Logger;

/**
 * Kafka producer for sending simulated log entries.
 * Uses Reactive Messaging Emitter to publish to the log-events topic.
 */
@ApplicationScoped
public class LogProducer {

    private static final Logger LOG = Logger.getLogger(LogProducer.class);

    @Inject
    @Channel("log-events-out")
    Emitter<LogEntry> logEmitter;

    /**
     * Send a log entry to Kafka.
     */
    public void sendLog(LogEntry logEntry) {
        logEmitter.send(logEntry)
                .whenComplete((success, failure) -> {
                    if (failure != null) {
                        LOG.errorf(failure, "Failed to send log entry: %s", logEntry);
                    } else {
                        LOG.debugf("Sent log entry to Kafka: %s", logEntry.getId());
                    }
                });
    }
}
