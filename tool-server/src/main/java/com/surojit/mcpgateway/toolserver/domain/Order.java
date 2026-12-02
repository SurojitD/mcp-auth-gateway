package com.surojit.mcpgateway.toolserver.domain;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * A customer order. {@code status} is always the last entry in {@code history}.
 *
 * @param routeId     the route that carries it; links the order to its driver
 * @param deliveredAt when it was handed over, or {@code null} if it never was (rescheduled or cancelled)
 */
public record Order(
        String orderId,
        Region region,
        String storeId,
        String routeId,
        TimeWindow promisedWindow,
        List<StatusChange> history,
        Instant deliveredAt) {

    public Order {
        Ids.require(orderId, Ids.ORDER, "orderId");
        Objects.requireNonNull(region, "region must not be null");
        Ids.require(storeId, Ids.STORE, "storeId");
        Ids.require(routeId, Ids.ROUTE, "routeId");
        Objects.requireNonNull(promisedWindow, "promisedWindow must not be null");
        history = List.copyOf(history);
        if (history.isEmpty()) {
            throw new IllegalArgumentException(orderId + ": history must not be empty");
        }
        for (int i = 1; i < history.size(); i++) {
            if (history.get(i).at().isBefore(history.get(i - 1).at())) {
                throw new IllegalArgumentException(orderId + ": history must be in time order");
            }
        }
        OrderStatus last = history.getLast().status();
        if (!last.isFinal()) {
            throw new IllegalArgumentException(orderId + ": history must end in a final status, not " + last);
        }
        boolean delivered = last == OrderStatus.ON_TIME || last == OrderStatus.DELIVERED_LATE;
        if (delivered != (deliveredAt != null)) {
            throw new IllegalArgumentException(
                    orderId + ": deliveredAt must be set exactly when the order ends ON_TIME or DELIVERED_LATE");
        }
        if (last == OrderStatus.ON_TIME && promisedWindow.minutesLate(deliveredAt) > 0) {
            throw new IllegalArgumentException(orderId + ": ON_TIME but delivered after the promised window");
        }
        if (last == OrderStatus.DELIVERED_LATE && promisedWindow.minutesLate(deliveredAt) == 0) {
            throw new IllegalArgumentException(orderId + ": DELIVERED_LATE but delivered inside the promised window");
        }
    }

    public OrderStatus status() {
        return history.getLast().status();
    }
}
