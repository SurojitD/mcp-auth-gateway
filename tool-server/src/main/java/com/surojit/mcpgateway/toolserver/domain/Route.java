package com.surojit.mcpgateway.toolserver.domain;

import java.util.List;
import java.util.Objects;

/** A driver's run of stops, in the order they are driven. */
public record Route(String routeId, String driverId, Region region, List<Stop> stops) {

    public Route {
        Ids.require(routeId, Ids.ROUTE, "routeId");
        Ids.require(driverId, Ids.DRIVER, "driverId");
        Objects.requireNonNull(region, "region must not be null");
        stops = List.copyOf(stops);
        if (stops.isEmpty()) {
            throw new IllegalArgumentException(routeId + ": a route needs at least one stop");
        }
        for (int i = 0; i < stops.size(); i++) {
            if (stops.get(i).sequence() != i + 1) {
                throw new IllegalArgumentException(routeId + ": stops must be numbered 1.." + stops.size() + " in order");
            }
        }
    }
}
