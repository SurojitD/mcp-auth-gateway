package com.surojit.mcpgateway.toolserver.data;

import com.surojit.mcpgateway.toolserver.domain.DelayAttribution;
import com.surojit.mcpgateway.toolserver.domain.Driver;
import com.surojit.mcpgateway.toolserver.domain.DriverEvent;
import com.surojit.mcpgateway.toolserver.domain.Order;
import com.surojit.mcpgateway.toolserver.domain.OrderStatus;
import com.surojit.mcpgateway.toolserver.domain.Route;
import com.surojit.mcpgateway.toolserver.domain.Stop;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * The whole synthetic dataset, read-only, with lookups by id. The four tools (step 4) read from this.
 *
 * <p>The constructor checks that the records agree with each other, so a generator bug stops the
 * tool server at startup instead of surfacing later as a confusing answer or a failed eval.
 */
public final class SyntheticWorld {

    private final List<Driver> drivers;
    private final List<Route> routes;
    private final List<Order> orders;
    private final List<DriverEvent> driverEvents;
    private final List<DelayAttribution> attributions;

    private final Map<String, Driver> driversById;
    private final Map<String, Route> routesById;
    private final Map<String, Order> ordersById;
    private final Map<String, DelayAttribution> attributionsByOrderId;
    private final Map<String, List<DriverEvent>> eventsByDriverId;

    public SyntheticWorld(List<Driver> drivers, List<Route> routes, List<Order> orders,
                          List<DriverEvent> driverEvents, List<DelayAttribution> attributions) {
        this.drivers = List.copyOf(drivers);
        this.routes = List.copyOf(routes);
        this.orders = List.copyOf(orders);
        this.driverEvents = List.copyOf(driverEvents);
        this.attributions = List.copyOf(attributions);

        this.driversById = index(this.drivers, Driver::driverId, "driver");
        this.routesById = index(this.routes, Route::routeId, "route");
        this.ordersById = index(this.orders, Order::orderId, "order");
        this.attributionsByOrderId = index(this.attributions, DelayAttribution::orderId, "attribution");
        this.eventsByDriverId = this.driverEvents.stream()
                .collect(Collectors.groupingBy(DriverEvent::driverId, Collectors.toUnmodifiableList()));

        checkReferences();
    }

    public List<Driver> drivers() {
        return drivers;
    }

    public List<Route> routes() {
        return routes;
    }

    public List<Order> orders() {
        return orders;
    }

    public List<DriverEvent> driverEvents() {
        return driverEvents;
    }

    public List<DelayAttribution> attributions() {
        return attributions;
    }

    public Optional<Order> order(String orderId) {
        return Optional.ofNullable(ordersById.get(orderId));
    }

    public Optional<Route> route(String routeId) {
        return Optional.ofNullable(routesById.get(routeId));
    }

    public Optional<Route> routeForOrder(String orderId) {
        return order(orderId).map(o -> routesById.get(o.routeId()));
    }

    public Optional<Driver> driver(String driverId) {
        return Optional.ofNullable(driversById.get(driverId));
    }

    /** The driver's events with {@code from <= timestamp < to}, oldest first. */
    public List<DriverEvent> driverEvents(String driverId, Instant from, Instant to) {
        return eventsByDriverId.getOrDefault(driverId, List.of()).stream()
                .filter(e -> !e.timestamp().isBefore(from) && e.timestamp().isBefore(to))
                .toList();
    }

    /** Empty for orders that arrived on time: there is nothing to explain. */
    public Optional<DelayAttribution> attribution(String orderId) {
        return Optional.ofNullable(attributionsByOrderId.get(orderId));
    }

    private void checkReferences() {
        for (Route route : routes) {
            Driver driver = driversById.get(route.driverId());
            require(driver != null, route.routeId() + " names unknown driver " + route.driverId());
            require(driver.region() == route.region(), route.routeId() + " and its driver are in different regions");
            for (Stop stop : route.stops()) {
                Order order = ordersById.get(stop.orderId());
                require(order != null, route.routeId() + " stops at unknown order " + stop.orderId());
                require(order.routeId().equals(route.routeId()), stop.orderId() + " is on " + route.routeId()
                        + " but says it is on " + order.routeId());
            }
        }
        for (Order order : orders) {
            Route route = routesById.get(order.routeId());
            require(route != null, order.orderId() + " names unknown route " + order.routeId());
            require(route.region() == order.region(), order.orderId() + " and its route are in different regions");
            boolean needsAttribution = order.status() != OrderStatus.ON_TIME;
            require(needsAttribution == attributionsByOrderId.containsKey(order.orderId()),
                    order.orderId() + " is " + order.status() + ": an attribution must exist exactly when it isn't ON_TIME");
        }
        for (DelayAttribution attribution : attributions) {
            require(ordersById.containsKey(attribution.orderId()), "attribution for unknown order " + attribution.orderId());
        }
        for (DriverEvent event : driverEvents) {
            require(driversById.containsKey(event.driverId()), "event for unknown driver " + event.driverId());
        }
    }

    private static <T> Map<String, T> index(List<T> items, Function<T, String> id, String kind) {
        return items.stream().collect(Collectors.toUnmodifiableMap(id, Function.identity(), (a, b) -> {
            throw new IllegalArgumentException("duplicate " + kind + " id " + id.apply(a));
        }));
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new IllegalStateException(message);
        }
    }
}
