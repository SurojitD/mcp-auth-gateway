package com.surojit.mcpgateway.toolserver.domain;

import java.time.Instant;
import java.util.Objects;

/**
 * One delivery on a route.
 *
 * @param sequence   1-based position on the route
 * @param actualEta  when the driver actually arrived, or {@code null} if the stop was never reached
 */
public record Stop(int sequence, String orderId, Instant plannedEta, Instant actualEta) {

    public Stop {
        if (sequence < 1) {
            throw new IllegalArgumentException("sequence must be 1 or more, was " + sequence);
        }
        Ids.require(orderId, Ids.ORDER, "orderId");
        Objects.requireNonNull(plannedEta, "plannedEta must not be null");
    }
}
