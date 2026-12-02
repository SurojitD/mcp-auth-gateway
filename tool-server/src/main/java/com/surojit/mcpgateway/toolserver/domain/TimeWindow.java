package com.surojit.mcpgateway.toolserver.domain;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

/** A half-open time range [start, end), used for an order's promised delivery window. */
public record TimeWindow(Instant start, Instant end) {

    public TimeWindow {
        Objects.requireNonNull(start, "start must not be null");
        Objects.requireNonNull(end, "end must not be null");
        if (!end.isAfter(start)) {
            throw new IllegalArgumentException("window end " + end + " must be after start " + start);
        }
    }

    public boolean contains(Instant instant) {
        return !instant.isBefore(start) && instant.isBefore(end);
    }

    /** Whole minutes {@code instant} falls after the window closes; 0 when inside or before it. */
    public long minutesLate(Instant instant) {
        return instant.isBefore(end) ? 0 : Duration.between(end, instant).toMinutes();
    }
}
