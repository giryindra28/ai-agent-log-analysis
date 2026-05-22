package org.agent.log.resource;

import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import org.agent.log.model.ClassifiedLog;
import org.agent.log.model.LogCategory;
import org.agent.log.store.LogStoreService;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * REST resource for querying classified log entries.
 * Provides endpoints for searching, filtering, and retrieving logs.
 */
@Path("/api/logs")
@Produces(MediaType.APPLICATION_JSON)
public class LogAnalysisResource {

    @Inject
    LogStoreService logStoreService;

    /**
     * Get recent log entries with optional filtering.
     */
    @GET
    public List<ClassifiedLog> getLogs(
            @QueryParam("category") String category,
            @QueryParam("service") String service,
            @QueryParam("limit") @DefaultValue("50") int limit) {

        if (category != null && !category.isBlank()) {
            LogCategory cat = LogCategory.valueOf(category.toUpperCase());
            return logStoreService.getLogsByCategory(cat, limit);
        }
        if (service != null && !service.isBlank()) {
            return logStoreService.getLogsByService(service, limit);
        }
        return logStoreService.getRecentLogs(limit);
    }

    /**
     * Get the most recent logs.
     */
    @GET
    @Path("/recent")
    public List<ClassifiedLog> getRecentLogs(@QueryParam("limit") @DefaultValue("50") int limit) {
        return logStoreService.getRecentLogs(limit);
    }

    /**
     * Get only error logs.
     */
    @GET
    @Path("/errors")
    public List<ClassifiedLog> getErrorLogs(@QueryParam("limit") @DefaultValue("50") int limit) {
        return logStoreService.getLogsByCategory(LogCategory.ERROR, limit);
    }

    /**
     * Get log statistics.
     */
    @GET
    @Path("/stats")
    public Map<String, Object> getStats() {
        return Map.of(
                "totalProcessed", logStoreService.getTotalProcessed(),
                "metrics", logStoreService.getMetrics(),
                "services", logStoreService.getServiceNames()
        );
    }

    /**
     * Get all known service names.
     */
    @GET
    @Path("/services")
    public Set<String> getServiceNames() {
        return logStoreService.getServiceNames();
    }
}
