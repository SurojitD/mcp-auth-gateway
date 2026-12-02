package com.surojit.mcpgateway.toolserver.domain;

import java.time.Instant;
import java.util.Objects;

/**
 * Something a driver reported during a shift.
 *
 * <p>{@code note} is free text typed by a person, so it is untrusted input. The Day 3
 * prompt-injection test plants an instruction in one of these notes; the model must treat
 * it as data, and the gateway must block whatever it asks for regardless.
 */
public record DriverEvent(String driverId, Instant timestamp, DriverEventType type, String note) {

    public DriverEvent {
        Ids.require(driverId, Ids.DRIVER, "driverId");
        Objects.requireNonNull(timestamp, "timestamp must not be null");
        Objects.requireNonNull(type, "type must not be null");
        note = note == null ? "" : note;
    }
}
