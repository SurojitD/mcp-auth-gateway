package com.surojit.mcpgateway.toolserver.domain;

import java.time.Instant;
import java.util.Objects;

/** One entry in an order's history: the status it moved to and when. */
public record StatusChange(OrderStatus status, Instant at) {

    public StatusChange {
        Objects.requireNonNull(status, "status must not be null");
        Objects.requireNonNull(at, "at must not be null");
    }
}
