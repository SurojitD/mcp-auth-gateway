package com.surojit.mcpgateway.toolserver.domain;

/** Where an order stands. Every status except ON_TIME is something an ops user would ask "why?" about. */
public enum OrderStatus {
    PLACED,
    OUT_FOR_DELIVERY,
    ON_TIME,
    DELIVERED_LATE,
    RESCHEDULED,
    CANCELLED;

    /** True for the statuses an order can end in; PLACED and OUT_FOR_DELIVERY only appear in its history. */
    public boolean isFinal() {
        return this != PLACED && this != OUT_FOR_DELIVERY;
    }
}
