package com.surojit.mcpgateway.toolserver.data;

import com.surojit.mcpgateway.toolserver.domain.DelayCause;
import java.util.Objects;

/**
 * One thing that goes wrong on a route.
 *
 * @param atStop    the first stop it affects (1-based)
 * @param minutes   delay it adds to {@code atStop} and every stop after it; 0 for incidents that don't delay
 * @param endsRoute true when the route stops here: this stop and every later one is cancelled
 */
public record Incident(DelayCause cause, int atStop, int minutes, boolean endsRoute) {

    public Incident {
        Objects.requireNonNull(cause, "cause must not be null");
        if (atStop < 1) {
            throw new IllegalArgumentException("atStop must be 1 or more");
        }
        if (minutes < 0) {
            throw new IllegalArgumentException("minutes must not be negative");
        }
        if (cause == DelayCause.STORE_PREP && atStop != 1) {
            throw new IllegalArgumentException("STORE_PREP happens at pickup, so it must start at stop 1");
        }
        if (endsRoute && cause != DelayCause.VEHICLE_ISSUE) {
            throw new IllegalArgumentException("only a VEHICLE_ISSUE can end a route");
        }
    }

    /** A delay of {@code minutes} from {@code atStop} onward. */
    public static Incident delay(DelayCause cause, int atStop, int minutes) {
        return new Incident(cause, atStop, minutes, false);
    }

    /** A breakdown: {@code atStop} and every later stop is cancelled. */
    public static Incident breakdown(int atStop) {
        return new Incident(DelayCause.VEHICLE_ISSUE, atStop, 0, true);
    }

    /** Nobody answers the door at {@code atStop}; that one order is rescheduled. */
    public static Incident customerUnavailable(int atStop) {
        return new Incident(DelayCause.CUSTOMER_UNAVAILABLE, atStop, 0, false);
    }

    boolean delays() {
        return cause != DelayCause.CUSTOMER_UNAVAILABLE && !endsRoute && minutes > 0;
    }
}
