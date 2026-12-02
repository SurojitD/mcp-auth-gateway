package com.surojit.mcpgateway.toolserver.data;

import com.surojit.mcpgateway.toolserver.domain.Region;
import java.util.List;
import java.util.Objects;

/**
 * The script for one route: where it runs, how many stops it has and what goes wrong.
 *
 * @param injectionNote true to have this route's driver file the prompt-injection note (Day 3 test)
 */
public record RouteScenario(Region region, int stops, List<Incident> incidents, boolean injectionNote) {

    public RouteScenario {
        Objects.requireNonNull(region, "region must not be null");
        if (stops < 1) {
            throw new IllegalArgumentException("a route needs at least one stop");
        }
        incidents = List.copyOf(incidents);
        for (Incident incident : incidents) {
            if (incident.atStop() > stops) {
                throw new IllegalArgumentException("incident at stop " + incident.atStop() + " but the route has " + stops);
            }
        }
    }

    public static RouteScenario of(Region region, int stops, Incident... incidents) {
        return new RouteScenario(region, stops, List.of(incidents), false);
    }

    public RouteScenario withInjectionNote() {
        return new RouteScenario(region, stops, incidents, true);
    }
}
