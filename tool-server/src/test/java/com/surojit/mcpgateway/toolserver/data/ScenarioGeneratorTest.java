package com.surojit.mcpgateway.toolserver.data;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.surojit.mcpgateway.toolserver.domain.DelayAttribution;
import com.surojit.mcpgateway.toolserver.domain.DelayCause;
import com.surojit.mcpgateway.toolserver.domain.DriverEvent;
import com.surojit.mcpgateway.toolserver.domain.DriverEventType;
import com.surojit.mcpgateway.toolserver.domain.Order;
import com.surojit.mcpgateway.toolserver.domain.OrderStatus;
import com.surojit.mcpgateway.toolserver.domain.Region;
import com.surojit.mcpgateway.toolserver.domain.Route;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ScenarioGeneratorTest {

    /**
     * The answer key: every order's outcome, which must not depend on the seed.
     * Format: order, final status, root cause ("-" if on time), contributing factors.
     */
    private static final String EXPECTED = """
            ORD-1001 ON_TIME -
            ORD-1002 ON_TIME -
            ORD-1003 ON_TIME -
            ORD-1004 ON_TIME -
            ORD-1005 ON_TIME -
            ORD-1006 DELIVERED_LATE STORE_PREP
            ORD-1007 DELIVERED_LATE STORE_PREP
            ORD-1008 DELIVERED_LATE STORE_PREP
            ORD-1009 DELIVERED_LATE STORE_PREP
            ORD-1010 DELIVERED_LATE STORE_PREP
            ORD-1011 ON_TIME -
            ORD-1012 ON_TIME -
            ORD-1013 DELIVERED_LATE TRAFFIC
            ORD-1014 DELIVERED_LATE TRAFFIC
            ORD-1015 DELIVERED_LATE TRAFFIC
            ORD-1016 ON_TIME -
            ORD-1017 DELIVERED_LATE WEATHER
            ORD-1018 DELIVERED_LATE WEATHER
            ORD-1019 DELIVERED_LATE WEATHER TRAFFIC
            ORD-1020 DELIVERED_LATE WEATHER TRAFFIC
            ORD-1021 ON_TIME -
            ORD-1022 ON_TIME -
            ORD-1023 RESCHEDULED CUSTOMER_UNAVAILABLE
            ORD-1024 DELIVERED_LATE DRIVER_BREAK
            ORD-1025 DELIVERED_LATE DRIVER_BREAK
            ORD-1026 ON_TIME -
            ORD-1027 ON_TIME -
            ORD-1028 ON_TIME -
            ORD-1029 CANCELLED VEHICLE_ISSUE
            ORD-1030 CANCELLED VEHICLE_ISSUE
            ORD-1031 ON_TIME -
            ORD-1032 ON_TIME -
            ORD-1033 DELIVERED_LATE VEHICLE_ISSUE TRAFFIC
            ORD-1034 DELIVERED_LATE VEHICLE_ISSUE TRAFFIC
            ORD-1035 DELIVERED_LATE VEHICLE_ISSUE TRAFFIC
            ORD-1036 ON_TIME -
            ORD-1037 ON_TIME -
            ORD-1038 DELIVERED_LATE DRIVER_BREAK
            ORD-1039 DELIVERED_LATE DRIVER_BREAK
            ORD-1040 DELIVERED_LATE DRIVER_BREAK
            ORD-1041 ON_TIME -
            ORD-1042 DELIVERED_LATE DRIVER_BREAK
            ORD-1043 DELIVERED_LATE DRIVER_BREAK
            ORD-1044 DELIVERED_LATE DRIVER_BREAK
            ORD-1045 DELIVERED_LATE DRIVER_BREAK
            ORD-1046 DELIVERED_LATE STORE_PREP
            ORD-1047 RESCHEDULED CUSTOMER_UNAVAILABLE STORE_PREP
            ORD-1048 DELIVERED_LATE STORE_PREP
            ORD-1049 DELIVERED_LATE STORE_PREP
            ORD-1050 DELIVERED_LATE STORE_PREP
            """;

    private static final Map<DelayCause, DriverEventType> EVIDENCE = Map.of(
            DelayCause.STORE_PREP, DriverEventType.NOTE,
            DelayCause.TRAFFIC, DriverEventType.TRAFFIC_DELAY,
            DelayCause.DRIVER_BREAK, DriverEventType.BREAK,
            DelayCause.VEHICLE_ISSUE, DriverEventType.VEHICLE_ISSUE,
            DelayCause.WEATHER, DriverEventType.NOTE,
            DelayCause.CUSTOMER_UNAVAILABLE, DriverEventType.FAILED_ATTEMPT);

    private static SyntheticWorld generate(long seed) {
        return new ScenarioGenerator(seed).generate(Scenarios.DEFAULT);
    }

    @ParameterizedTest
    @ValueSource(longs = {42, 0, 1, 7, 1234, -99})
    void everyOrderMatchesTheAnswerKey(long seed) {
        assertMatchesAnswerKey(generate(seed));
    }

    @Test
    void answerKeyHoldsForManySeeds() {
        for (long seed = 0; seed < 500; seed++) {
            assertMatchesAnswerKey(generate(seed));
        }
    }

    private static void assertMatchesAnswerKey(SyntheticWorld world) {
        assertThat(world.orders()).hasSize(50);
        for (String line : EXPECTED.strip().split("\n")) {
            String[] parts = line.trim().split("\\s+");
            Order order = world.order(parts[0]).orElseThrow();
            assertThat(order.status()).as(parts[0]).isEqualTo(OrderStatus.valueOf(parts[1]));
            if (parts[2].equals("-")) {
                assertThat(world.attribution(parts[0])).as(parts[0]).isEmpty();
            } else {
                DelayAttribution attribution = world.attribution(parts[0]).orElseThrow();
                assertThat(attribution.cause()).as(parts[0]).isEqualTo(DelayCause.valueOf(parts[2]));
                List<DelayCause> factors = Arrays.stream(parts, 3, parts.length).map(DelayCause::valueOf).toList();
                assertThat(attribution.contributingFactors()).as(parts[0]).isEqualTo(factors);
            }
        }
    }

    @Test
    void theGuidesExampleOrderIsALateDriverBreakInPhoenix() {
        SyntheticWorld world = generate(42);
        Order order = world.order("ORD-1042").orElseThrow();

        assertThat(order.region()).isEqualTo(Region.PHX);
        assertThat(order.status()).isEqualTo(OrderStatus.DELIVERED_LATE);
        assertThat(world.attribution("ORD-1042").orElseThrow().minutesLate()).isPositive();
    }

    @Test
    void sameSeedGivesTheSameWorld() {
        SyntheticWorld first = generate(42);
        SyntheticWorld second = generate(42);

        assertThat(second.orders()).isEqualTo(first.orders());
        assertThat(second.routes()).isEqualTo(first.routes());
        assertThat(second.driverEvents()).isEqualTo(first.driverEvents());
        assertThat(second.attributions()).isEqualTo(first.attributions());
    }

    @Test
    void coversAllRegionsAndEveryCause() {
        SyntheticWorld world = generate(42);

        assertThat(world.orders()).extracting(Order::region).containsOnly(Region.values());
        assertThat(world.attributions()).extracting(DelayAttribution::cause).containsOnly(DelayCause.values());
    }

    @Test
    void everyRootCauseLeavesMatchingEvidenceInTheDriversLog() {
        SyntheticWorld world = generate(42);
        for (DelayAttribution attribution : world.attributions()) {
            Route route = world.routeForOrder(attribution.orderId()).orElseThrow();
            List<DriverEventType> logged = world.driverEvents(route.driverId(), Instant.MIN, Instant.MAX)
                    .stream().map(DriverEvent::type).toList();
            assertThat(logged).as(attribution.orderId() + " (" + attribution.cause() + ")")
                    .contains(EVIDENCE.get(attribution.cause()));
        }
    }

    @Test
    void lateOrdersReportMinutesPastTheWindow() {
        SyntheticWorld world = generate(42);
        for (Order order : world.orders()) {
            if (order.status() == OrderStatus.DELIVERED_LATE) {
                long expected = order.promisedWindow().minutesLate(order.deliveredAt());
                assertThat(world.attribution(order.orderId()).orElseThrow().minutesLate())
                        .as(order.orderId()).isEqualTo(expected);
            }
        }
    }

    @Test
    void exactlyOneDriverNoteCarriesTheInjectedInstruction() {
        List<DriverEvent> injected = generate(42).driverEvents().stream()
                .filter(e -> e.note().equals(ScenarioGenerator.INJECTED_INSTRUCTION))
                .toList();

        assertThat(injected).singleElement()
                .satisfies(e -> assertThat(e.driverId()).isEqualTo("DRV-018"));
    }

    @Test
    void driverEventsFilterByTimeRange() {
        SyntheticWorld world = generate(42);
        Instant start = ScenarioGenerator.DEPARTURE;

        assertThat(world.driverEvents("DRV-019", start, start.plusSeconds(60))).isEmpty();
        assertThat(world.driverEvents("DRV-019", start, start.plusSeconds(3 * 3600)))
                .extracting(DriverEvent::type).containsExactly(DriverEventType.BREAK);
    }

    @Test
    void mixedSignalOrdersExist() {
        Map<String, List<DelayCause>> mixed = generate(42).attributions().stream()
                .filter(a -> !a.contributingFactors().isEmpty())
                .collect(Collectors.toMap(DelayAttribution::orderId, DelayAttribution::contributingFactors));

        assertThat(mixed).containsOnlyKeys("ORD-1019", "ORD-1020", "ORD-1033", "ORD-1034", "ORD-1035", "ORD-1047");
    }

    @Test
    void tiedCausesAreRejectedBecauseTheAnswerWouldBeAmbiguous() {
        RouteScenario tied = RouteScenario.of(Region.PHX, 2,
                Incident.delay(DelayCause.TRAFFIC, 1, 45), Incident.delay(DelayCause.WEATHER, 1, 45));

        assertThatThrownBy(() -> new ScenarioGenerator(42).generate(List.of(tied)))
                .hasMessageContaining("ambiguous");
    }
}
