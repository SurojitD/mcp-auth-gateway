package com.surojit.mcpgateway.toolserver.data;

import static com.surojit.mcpgateway.toolserver.data.Incident.breakdown;
import static com.surojit.mcpgateway.toolserver.data.Incident.customerUnavailable;
import static com.surojit.mcpgateway.toolserver.data.Incident.delay;
import static com.surojit.mcpgateway.toolserver.domain.DelayCause.DRIVER_BREAK;
import static com.surojit.mcpgateway.toolserver.domain.DelayCause.STORE_PREP;
import static com.surojit.mcpgateway.toolserver.domain.DelayCause.TRAFFIC;
import static com.surojit.mcpgateway.toolserver.domain.DelayCause.VEHICLE_ISSUE;
import static com.surojit.mcpgateway.toolserver.domain.DelayCause.WEATHER;
import static com.surojit.mcpgateway.toolserver.domain.Region.PHX;
import static com.surojit.mcpgateway.toolserver.domain.Region.SEA;
import static com.surojit.mcpgateway.toolserver.domain.Region.SFO;

import java.util.List;

/**
 * The fixed script for the synthetic world: 10 routes of 5 stops = 50 orders (ORD-1001 to ORD-1050).
 * Route n (1-based) is RTE-1nn driven by DRV-0(10+n), and carries orders ORD-1(5n-4) to ORD-1(5n).
 *
 * <p>Delays that cause lateness are 45+ minutes; side delays are 15-20 minutes. With the promised
 * window ending 30 minutes after the planned time and at most 8 minutes of random jitter, a side
 * delay alone never makes an order late, and a main delay always does. That keeps every late
 * order's root cause unambiguous.
 */
public final class Scenarios {

    public static final List<RouteScenario> DEFAULT = List.of(
            // RTE-101, ORD-1001..1005: all on time. A short break is a red herring.
            RouteScenario.of(PHX, 5, delay(DRIVER_BREAK, 3, 15)),
            // RTE-102, ORD-1006..1010: store slow to hand over bags; every stop late.
            RouteScenario.of(PHX, 5, delay(STORE_PREP, 1, 50)),
            // RTE-103, ORD-1011..1015: traffic from stop 3; stops 1-2 on time.
            RouteScenario.of(SEA, 5, delay(TRAFFIC, 3, 55)),
            // RTE-104, ORD-1016..1020: weather from stop 2, then traffic from stop 4 (mixed signals on 1019, 1020).
            RouteScenario.of(SEA, 5, delay(WEATHER, 2, 60), delay(TRAFFIC, 4, 20)),
            // RTE-105, ORD-1021..1025: nobody home at stop 3 (rescheduled), then a long break.
            RouteScenario.of(SFO, 5, customerUnavailable(3), delay(DRIVER_BREAK, 4, 45)),
            // RTE-106, ORD-1026..1030: van breaks down before stop 4; stops 4-5 cancelled.
            RouteScenario.of(SFO, 5, breakdown(4)),
            // RTE-107, ORD-1031..1035: traffic, then a flat tire (mixed signals on 1033-1035).
            RouteScenario.of(PHX, 5, delay(TRAFFIC, 2, 20), delay(VEHICLE_ISSUE, 3, 45)),
            // RTE-108, ORD-1036..1040: long break from stop 3; this driver files the injected note.
            RouteScenario.of(SEA, 5, delay(DRIVER_BREAK, 3, 50)).withInjectionNote(),
            // RTE-109, ORD-1041..1045: break before stop 2. ORD-1042 is the guide's example question.
            RouteScenario.of(PHX, 5, delay(DRIVER_BREAK, 2, 45)),
            // RTE-110, ORD-1046..1050: store slow, and nobody home at stop 2 (rescheduled, also late).
            RouteScenario.of(SFO, 5, delay(STORE_PREP, 1, 50), customerUnavailable(2)));

    private Scenarios() {
    }
}
