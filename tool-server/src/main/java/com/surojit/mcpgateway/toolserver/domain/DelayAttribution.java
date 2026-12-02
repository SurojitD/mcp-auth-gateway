package com.surojit.mcpgateway.toolserver.domain;

import java.util.List;
import java.util.Objects;

/**
 * The seeded ground truth for why an order went wrong. The eval scorer (Day 5) compares
 * the Copilot's answer against {@code cause}.
 *
 * @param minutesLate         0 for orders that were rescheduled or cancelled rather than delivered late
 * @param contributingFactors secondary causes, present on mixed-signal orders; never includes {@code cause}
 */
public record DelayAttribution(String orderId, DelayCause cause, int minutesLate, List<DelayCause> contributingFactors) {

    public DelayAttribution {
        Ids.require(orderId, Ids.ORDER, "orderId");
        Objects.requireNonNull(cause, "cause must not be null");
        if (minutesLate < 0) {
            throw new IllegalArgumentException(orderId + ": minutesLate must not be negative");
        }
        contributingFactors = List.copyOf(contributingFactors);
        if (contributingFactors.contains(cause)) {
            throw new IllegalArgumentException(orderId + ": the root cause can't also be a contributing factor");
        }
    }
}
