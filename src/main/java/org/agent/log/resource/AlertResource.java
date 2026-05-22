package org.agent.log.resource;

import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.agent.log.anomaly.AnomalyDetectionService;
import org.agent.log.model.AnomalyAlert;

import java.util.List;
import java.util.Map;

/**
 * REST resource for managing anomaly alerts.
 */
@Path("/api/alerts")
@Produces(MediaType.APPLICATION_JSON)
public class AlertResource {

    @Inject
    AnomalyDetectionService anomalyDetectionService;

    /**
     * Get all active alerts.
     */
    @GET
    public List<AnomalyAlert> getActiveAlerts() {
        return anomalyDetectionService.getActiveAlerts();
    }

    /**
     * Acknowledge an alert.
     */
    @POST
    @Path("/{alertId}/acknowledge")
    public Response acknowledgeAlert(@PathParam("alertId") String alertId) {
        boolean success = anomalyDetectionService.acknowledgeAlert(alertId);
        if (success) {
            return Response.ok(Map.of("status", "acknowledged", "alertId", alertId)).build();
        }
        return Response.status(Response.Status.NOT_FOUND)
                .entity(Map.of("error", "Alert not found", "alertId", alertId))
                .build();
    }
}
