package org.agent.log.consumer;

import io.quarkus.kafka.client.serialization.ObjectMapperDeserializer;
import org.agent.log.model.LogEntry;

/**
 * Kafka deserializer for LogEntry objects.
 * Uses Jackson ObjectMapper to deserialize JSON messages from Kafka.
 */
public class LogEntryDeserializer extends ObjectMapperDeserializer<LogEntry> {

    public LogEntryDeserializer() {
        super(LogEntry.class);
    }
}
