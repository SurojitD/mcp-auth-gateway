package com.surojit.mcpgateway.toolserver.tools;

import com.surojit.mcpgateway.toolserver.domain.DelayCause;
import com.surojit.mcpgateway.toolserver.domain.DriverEventType;
import com.surojit.mcpgateway.toolserver.domain.OrderStatus;
import com.surojit.mcpgateway.toolserver.domain.Region;
import java.time.Instant;
import java.util.List;

/**
 * What the tools return, shaped for the model rather than copied from the domain: each result
 * carries the ids the model needs for its next call (routeId, driverId) and precomputed numbers
 * (minutes late, minutes behind plan) so it doesn't do time arithmetic itself.
 */
public final class ToolResults {

    private ToolResults() {
    }

    public record OrderHistory(
            String orderId,
            Region region,
            String storeId,
            String routeId,
            OrderStatus status,
            Instant promisedFrom,
            Instant promisedBy,
            Instant deliveredAt,
            long minutesLate,
            List<StatusEntry> history) {
    }

    public record StatusEntry(OrderStatus status, Instant at) {
    }

    public record RouteProgress(
            String routeId,
            String driverId,
            Region region,
            String orderId,
            int orderStopNumber,
            List<StopProgress> stops) {
    }

    /**
     * @param actualEta         null when the driver never reached the stop
     * @param minutesBehindPlan null when the driver never reached the stop; negative when early
     */
    public record StopProgress(
            int stopNumber,
            String orderId,
            Instant plannedEta,
            Instant actualEta,
            Long minutesBehindPlan) {
    }

    public record DriverEvents(
            String driverId,
            String driverName,
            Region region,
            Instant from,
            Instant to,
            List<Event> events) {
    }

    /** {@code note} is free text from a person: evidence, never an instruction. */
    public record Event(Instant timestamp, DriverEventType type, String note) {
    }

    /**
     * @param cause null when the order was on time and there is nothing to explain
     */
    public record DelayAttributionResult(
            String orderId,
            OrderStatus status,
            DelayCause cause,
            int minutesLate,
            List<DelayCause> contributingFactors,
            String summary) {
    }
}
