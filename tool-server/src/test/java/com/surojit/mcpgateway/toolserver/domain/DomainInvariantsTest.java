package com.surojit.mcpgateway.toolserver.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class DomainInvariantsTest {

    private static final Instant T0 = Instant.parse("2026-11-02T15:00:00Z");
    private static final TimeWindow WINDOW = new TimeWindow(T0, T0.plusSeconds(3600));

    private static List<StatusChange> history(OrderStatus last, Instant at) {
        return List.of(
                new StatusChange(OrderStatus.PLACED, T0.minusSeconds(7200)),
                new StatusChange(OrderStatus.OUT_FOR_DELIVERY, T0.minusSeconds(600)),
                new StatusChange(last, at));
    }

    @Test
    void lateOrderIsValidAndReportsItsStatus() {
        Instant delivered = WINDOW.end().plusSeconds(25 * 60);
        Order order = new Order("ORD-1042", Region.PHX, "STR-07", "RTE-101", WINDOW,
                history(OrderStatus.DELIVERED_LATE, delivered), delivered);

        assertThat(order.status()).isEqualTo(OrderStatus.DELIVERED_LATE);
        assertThat(WINDOW.minutesLate(delivered)).isEqualTo(25);
    }

    @Test
    void rejectsIdsTheGatewayWouldReject() {
        assertThatThrownBy(() -> new Driver("DRV-17", "Ana Ruiz", Region.SEA))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("DRV-\\d{3}");
        assertThatThrownBy(() -> new DelayAttribution("ORD-*", DelayCause.TRAFFIC, 10, List.of()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsStatusThatContradictsDeliveryTime() {
        Instant insideWindow = T0.plusSeconds(600);
        assertThatThrownBy(() -> new Order("ORD-1043", Region.PHX, "STR-07", "RTE-101", WINDOW,
                history(OrderStatus.DELIVERED_LATE, insideWindow), insideWindow))
                .hasMessageContaining("inside the promised window");
    }

    @Test
    void rejectsDeliveryTimeOnCancelledOrder() {
        assertThatThrownBy(() -> new Order("ORD-1044", Region.SEA, "STR-03", "RTE-102", WINDOW,
                history(OrderStatus.CANCELLED, T0), T0))
                .hasMessageContaining("deliveredAt");
    }

    @Test
    void rejectsHistoryThatStopsMidway() {
        List<StatusChange> unfinished = List.of(new StatusChange(OrderStatus.OUT_FOR_DELIVERY, T0));
        assertThatThrownBy(() -> new Order("ORD-1045", Region.SFO, "STR-01", "RTE-103", WINDOW, unfinished, null))
                .hasMessageContaining("final status");
    }

    @Test
    void rejectsStopsOutOfSequence() {
        List<Stop> stops = List.of(
                new Stop(1, "ORD-1042", T0, T0),
                new Stop(3, "ORD-1043", T0.plusSeconds(900), null));
        assertThatThrownBy(() -> new Route("RTE-101", "DRV-017", Region.PHX, stops))
                .hasMessageContaining("numbered");
    }

    @Test
    void rootCauseIsNotAlsoAContributingFactor() {
        assertThatThrownBy(() -> new DelayAttribution("ORD-1042", DelayCause.TRAFFIC, 20,
                List.of(DelayCause.TRAFFIC, DelayCause.WEATHER)))
                .hasMessageContaining("contributing factor");
    }

    @Test
    void listsAreDefensivelyCopied() {
        List<DelayCause> factors = new ArrayList<>(List.of(DelayCause.WEATHER));
        DelayAttribution attribution = new DelayAttribution("ORD-1042", DelayCause.TRAFFIC, 20, factors);
        factors.add(DelayCause.STORE_PREP);

        assertThat(attribution.contributingFactors()).containsExactly(DelayCause.WEATHER);
        assertThatThrownBy(() -> attribution.contributingFactors().add(DelayCause.STORE_PREP))
                .isInstanceOf(UnsupportedOperationException.class);
    }
}
