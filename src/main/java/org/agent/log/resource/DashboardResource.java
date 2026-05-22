package org.agent.log.resource;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.sse.OutboundSseEvent;
import jakarta.ws.rs.sse.Sse;
import jakarta.ws.rs.sse.SseEventSink;
import org.agent.log.anomaly.AnomalyDetectionService;
import org.agent.log.model.AnomalyAlert;
import org.agent.log.model.ClassifiedLog;
import org.agent.log.model.DashboardMetrics;
import org.agent.log.store.LogStoreService;
import org.jboss.logging.Logger;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * REST resource for the monitoring dashboard.
 * Provides metrics endpoints and Server-Sent Events (SSE) for real-time updates.
 */
@Path("/api/dashboard")
@ApplicationScoped
public class DashboardResource {

    private static final Logger LOG = Logger.getLogger(DashboardResource.class);

    @Inject
    LogStoreService logStoreService;

    @Inject
    AnomalyDetectionService anomalyDetectionService;

    @Inject
    ObjectMapper objectMapper;

    private final List<SseEventSink> logSinks = new CopyOnWriteArrayList<>();
    private final List<SseEventSink> alertSinks = new CopyOnWriteArrayList<>();
    private Sse sse;

    /**
     * Get current dashboard metrics.
     */
    @GET
    @Path("/metrics")
    @Produces(MediaType.APPLICATION_JSON)
    public DashboardMetrics getMetrics() {
        DashboardMetrics metrics = logStoreService.getMetrics();
        metrics.setActiveAlerts(anomalyDetectionService.getActiveAlerts());
        metrics.setErrorRatePerMinute(anomalyDetectionService.getErrorRatePerMinute());
        return metrics;
    }

    /**
     * SSE endpoint for real-time log stream.
     */
    @GET
    @Path("/stream/logs")
    @Produces(MediaType.SERVER_SENT_EVENTS)
    public void streamLogs(@Context SseEventSink sink, @Context Sse sse) {
        this.sse = sse;
        logSinks.add(sink);
        LOG.info("New SSE client connected for log stream");

        // Clean up when client disconnects
        sink.close().whenComplete((v, e) -> {
            logSinks.remove(sink);
            LOG.info("SSE client disconnected from log stream");
        });
    }

    /**
     * SSE endpoint for real-time alert stream.
     */
    @GET
    @Path("/stream/alerts")
    @Produces(MediaType.SERVER_SENT_EVENTS)
    public void streamAlerts(@Context SseEventSink sink, @Context Sse sse) {
        this.sse = sse;
        alertSinks.add(sink);
        LOG.info("New SSE client connected for alert stream");

        sink.close().whenComplete((v, e) -> {
            alertSinks.remove(sink);
            LOG.info("SSE client disconnected from alert stream");
        });
    }

    /**
     * Broadcast a classified log to all SSE subscribers.
     */
    public void broadcastLog(ClassifiedLog classifiedLog) {
        if (sse == null || logSinks.isEmpty()) return;

        try {
            String json = objectMapper.writeValueAsString(classifiedLog);
            OutboundSseEvent event = sse.newEventBuilder()
                    .name("log")
                    .data(json)
                    .build();

            logSinks.removeIf(SseEventSink::isClosed);
            for (SseEventSink sink : logSinks) {
                sink.send(event).exceptionally(e -> {
                    logSinks.remove(sink);
                    return null;
                });
            }
        } catch (JsonProcessingException e) {
            LOG.error("Failed to serialize classified log for SSE", e);
        }
    }

    /**
     * Broadcast an anomaly alert to all SSE subscribers.
     */
    public void broadcastAlert(AnomalyAlert alert) {
        if (sse == null || alertSinks.isEmpty()) return;

        try {
            String json = objectMapper.writeValueAsString(alert);
            OutboundSseEvent event = sse.newEventBuilder()
                    .name("alert")
                    .data(json)
                    .build();

            alertSinks.removeIf(SseEventSink::isClosed);
            for (SseEventSink sink : alertSinks) {
                sink.send(event).exceptionally(e -> {
                    alertSinks.remove(sink);
                    return null;
                });
            }
        } catch (JsonProcessingException e) {
            LOG.error("Failed to serialize alert for SSE", e);
        }
    }
}
