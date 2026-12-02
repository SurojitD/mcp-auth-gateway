package com.surojit.mcpgateway.toolserver.domain;

/** The root causes a scenario can seed. Each order is generated from exactly one of these. */
public enum DelayCause {
    STORE_PREP,
    TRAFFIC,
    DRIVER_BREAK,
    VEHICLE_ISSUE,
    CUSTOMER_UNAVAILABLE,
    WEATHER
}
