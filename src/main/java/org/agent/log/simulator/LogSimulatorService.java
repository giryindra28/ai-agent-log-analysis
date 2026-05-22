package org.agent.log.simulator;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.agent.log.model.LogEntry;
import org.jboss.logging.Logger;

import java.util.*;

/**
 * Service for generating simulated log entries for testing.
 * Produces realistic log messages covering all categories (ERROR, WARNING, INFO).
 */
@ApplicationScoped
public class LogSimulatorService {

    private static final Logger LOG = Logger.getLogger(LogSimulatorService.class);

    @Inject
    LogProducer logProducer;

    private static final List<String> SERVICE_NAMES = List.of(
            "user-service", "order-service", "payment-service",
            "inventory-service", "notification-service", "gateway-service"
    );

    private static final List<LogTemplate> ERROR_TEMPLATES = List.of(
            new LogTemplate("ERROR", "java.lang.NullPointerException: Cannot invoke method on null reference at com.example.UserService.getUser(UserService.java:42)"),
            new LogTemplate("ERROR", "Connection refused to database host db-primary:5432 - connection reset"),
            new LogTemplate("FATAL", "OutOfMemoryError: Java heap space - unable to allocate 256MB"),
            new LogTemplate("ERROR", "HTTP 500 Internal Server Error: Unhandled exception in request handler"),
            new LogTemplate("SEVERE", "Deadlock detected between threads pool-1-thread-3 and pool-1-thread-7"),
            new LogTemplate("ERROR", "org.hibernate.exception.JDBCConnectionException: Unable to acquire JDBC Connection"),
            new LogTemplate("ERROR", "Circuit breaker tripped for downstream-api after 10 consecutive failures"),
            new LogTemplate("ERROR", "javax.net.ssl.SSLHandshakeException: Remote host terminated the handshake")
    );

    private static final List<LogTemplate> WARNING_TEMPLATES = List.of(
            new LogTemplate("WARN", "High memory usage detected: 85% of heap utilized"),
            new LogTemplate("WARNING", "Request timeout after 30000ms for /api/orders/bulk-export"),
            new LogTemplate("WARN", "Deprecated API endpoint /v1/users called, use /v2/users instead"),
            new LogTemplate("WARN", "Retry attempt 3/5 for message processing on queue orders-queue"),
            new LogTemplate("WARNING", "Slow query detected: SELECT * FROM orders took 4523ms"),
            new LogTemplate("WARN", "Rate limit approaching: 450/500 requests per minute for client-id-789"),
            new LogTemplate("WARN", "Connection pool near capacity: 18/20 active connections"),
            new LogTemplate("WARNING", "Disk space warning: /var/log partition at 90% capacity")
    );

    private static final List<LogTemplate> INFO_TEMPLATES = List.of(
            new LogTemplate("INFO", "Application started successfully on port 8080 in 2.3 seconds"),
            new LogTemplate("INFO", "User authentication successful for user-id: usr_abc123"),
            new LogTemplate("INFO", "Order ORD-2024-78901 processed successfully, total: $129.99"),
            new LogTemplate("INFO", "Health check passed: all 5 downstream services healthy"),
            new LogTemplate("INFO", "Cache refreshed: 1,250 entries loaded in 340ms"),
            new LogTemplate("INFO", "Scheduled job 'daily-report' completed successfully"),
            new LogTemplate("INFO", "New connection established to Redis cluster at redis-primary:6379"),
            new LogTemplate("INFO", "Database migration v42 applied successfully in 1.2 seconds")
    );

    private final Random random = new Random();

    /**
     * Generate a batch of random mixed log entries.
     * Distribution: 60% INFO, 25% WARNING, 15% ERROR
     */
    public int generateMixedLogs(int count) {
        LOG.infof("Generating %d mixed log entries...", count);
        int sent = 0;
        for (int i = 0; i < count; i++) {
            double roll = random.nextDouble();
            LogTemplate template;
            if (roll < 0.15) {
                template = ERROR_TEMPLATES.get(random.nextInt(ERROR_TEMPLATES.size()));
            } else if (roll < 0.40) {
                template = WARNING_TEMPLATES.get(random.nextInt(WARNING_TEMPLATES.size()));
            } else {
                template = INFO_TEMPLATES.get(random.nextInt(INFO_TEMPLATES.size()));
            }

            LogEntry entry = new LogEntry(
                    SERVICE_NAMES.get(random.nextInt(SERVICE_NAMES.size())),
                    template.level(),
                    template.message()
            );

            logProducer.sendLog(entry);
            sent++;
        }
        LOG.infof("Generated %d log entries", sent);
        return sent;
    }

    /**
     * Generate a burst of error logs from a single service to trigger anomaly detection.
     */
    public int generateErrorBurst(String serviceName, int count) {
        if (serviceName == null || serviceName.isBlank()) {
            serviceName = SERVICE_NAMES.get(random.nextInt(SERVICE_NAMES.size()));
        }
        LOG.infof("Generating error burst: %d errors from %s", count, serviceName);

        for (int i = 0; i < count; i++) {
            LogTemplate template = ERROR_TEMPLATES.get(random.nextInt(ERROR_TEMPLATES.size()));
            LogEntry entry = new LogEntry(serviceName, template.level(), template.message());
            logProducer.sendLog(entry);
        }

        LOG.infof("Error burst complete: %d errors from %s", count, serviceName);
        return count;
    }

    record LogTemplate(String level, String message) {}
}
