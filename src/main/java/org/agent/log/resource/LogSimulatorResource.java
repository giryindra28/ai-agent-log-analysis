package org.agent.log.resource;

import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import org.agent.log.simulator.LogSimulatorService;

import java.util.Map;

/**
 * REST resource for the log simulator.
 * Provides endpoints to generate sample log data for testing.
 */
@Path("/api/simulator")
@Produces(MediaType.APPLICATION_JSON)
public class LogSimulatorResource {

    @Inject
    LogSimulatorService simulatorService;

    /**
     * Generate a batch of mixed log entries.
     */
    @POST
    @Path("/generate")
    public Map<String, Object> generateLogs(@QueryParam("count") @DefaultValue("20") int count) {
        int sent = simulatorService.generateMixedLogs(count);
        return Map.of(
                "status", "success",
                "message", "Generated " + sent + " log entries",
                "count", sent
        );
    }

    /**
     * Generate a burst of error logs to trigger anomaly detection.
     */
    @POST
    @Path("/burst")
    public Map<String, Object> generateErrorBurst(
            @QueryParam("service") String serviceName,
            @QueryParam("count") @DefaultValue("10") int count) {
        int sent = simulatorService.generateErrorBurst(serviceName, count);
        return Map.of(
                "status", "success",
                "message", "Generated error burst: " + sent + " errors",
                "count", sent,
                "service", serviceName != null ? serviceName : "random"
        );
    }
}
