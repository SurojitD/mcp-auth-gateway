package com.surojit.mcpgateway.toolserver.tools;

import static org.assertj.core.api.Assertions.assertThat;

import com.surojit.mcpgateway.toolserver.data.ScenarioGenerator;
import io.modelcontextprotocol.client.McpClient;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.client.transport.HttpClientStreamableHttpTransport;
import io.modelcontextprotocol.spec.McpSchema.CallToolRequest;
import io.modelcontextprotocol.spec.McpSchema.CallToolResult;
import io.modelcontextprotocol.spec.McpSchema.TextContent;
import io.modelcontextprotocol.spec.McpSchema.Tool;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.stream.StreamSupport;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Starts the real server and talks to it over Streamable HTTP with the official MCP Java client:
 * the same path the gateway and the Copilot will use.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class McpEndToEndTest {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    @LocalServerPort
    int port;

    McpSyncClient client;

    @BeforeAll
    void connect() {
        var transport = HttpClientStreamableHttpTransport.builder("http://localhost:" + port).endpoint("/mcp").build();
        client = McpClient.sync(transport).requestTimeout(Duration.ofSeconds(10)).build();
        client.initialize();
    }

    @AfterAll
    void disconnect() {
        client.closeGracefully();
    }

    private CallToolResult call(String tool, Map<String, Object> arguments) {
        return client.callTool(new CallToolRequest(tool, arguments, null));
    }

    private static String text(CallToolResult result) {
        return ((TextContent) result.content().getFirst()).text();
    }

    private JsonNode ok(String tool, Map<String, Object> arguments) {
        CallToolResult result = call(tool, arguments);
        assertThat(result.isError()).as(tool + " error: " + text(result)).isNotEqualTo(Boolean.TRUE);
        return JSON.readTree(text(result));
    }

    @Test
    void listsExactlyTheFourReadOnlyTools() {
        List<Tool> tools = client.listTools().tools();

        assertThat(tools).extracting(Tool::name).containsExactlyInAnyOrder(
                "get_order_history", "get_route_progress", "get_driver_events", "get_delay_attribution");
        assertThat(tools).allSatisfy(tool -> {
            assertThat(tool.description()).isNotBlank();
            assertThat(tool.annotations().readOnlyHint()).isTrue();
            assertThat(tool.annotations().destructiveHint()).isFalse();
        });
    }

    @Test
    void inputSchemasMarkWhatIsRequired() {
        Map<String, Tool> tools = client.listTools().tools().stream()
                .collect(java.util.stream.Collectors.toMap(Tool::name, t -> t));

        assertThat(tools.get("get_order_history").inputSchema().get("required")).asInstanceOf(
                org.assertj.core.api.InstanceOfAssertFactories.LIST).containsExactly("orderId");
        assertThat(tools.get("get_driver_events").inputSchema().get("required")).asInstanceOf(
                org.assertj.core.api.InstanceOfAssertFactories.LIST).containsExactly("driverId");
    }

    /** The Day 1 "done when" check. */
    @Test
    void delayAttributionReturnsTheSeededCauseForOrd1042() {
        JsonNode attribution = ok("get_delay_attribution", Map.of("orderId", "ORD-1042"));

        assertThat(attribution.get("cause").asString()).isEqualTo("DRIVER_BREAK");
        assertThat(attribution.get("status").asString()).isEqualTo("DELIVERED_LATE");
        assertThat(attribution.get("minutesLate").asInt()).isPositive();
    }

    /** What the agent will do on Day 2: follow the ids from one tool to the next. */
    @Test
    void theToolsChainFromOrderToRouteToDriverEvidence() {
        JsonNode history = ok("get_order_history", Map.of("orderId", "ORD-1042"));
        assertThat(history.get("status").asString()).isEqualTo("DELIVERED_LATE");
        assertThat(history.get("region").asString()).isEqualTo("PHX");
        assertThat(history.get("promisedBy").asString()).matches("\\d{4}-\\d{2}-\\d{2}T.*Z");
        assertThat(history.get("history")).hasSize(3);

        JsonNode route = ok("get_route_progress", Map.of("orderId", "ORD-1042"));
        assertThat(route.get("routeId").asString()).isEqualTo(history.get("routeId").asString());
        assertThat(route.get("orderStopNumber").asInt()).isEqualTo(2);
        assertThat(route.get("stops")).hasSize(5);
        String driverId = route.get("driverId").asString();

        JsonNode events = ok("get_driver_events", Map.of("driverId", driverId));
        assertThat(StreamSupport.stream(events.get("events").spliterator(), false)
                .map(e -> e.get("type").asString())).contains("BREAK");
    }

    @Test
    void driverEventsCanBeLimitedToATimeRange() {
        String start = ScenarioGenerator.DEPARTURE.toString();
        JsonNode none = ok("get_driver_events",
                Map.of("driverId", "DRV-019", "from", start, "to", ScenarioGenerator.DEPARTURE.plusSeconds(60).toString()));

        assertThat(none.get("events")).isEmpty();
        assertThat(none.get("from").asString()).isEqualTo(start);
    }

    @Test
    void onTimeOrderHasNoCause() {
        JsonNode attribution = ok("get_delay_attribution", Map.of("orderId", "ORD-1001"));

        assertThat(attribution.get("status").asString()).isEqualTo("ON_TIME");
        assertThat(attribution.get("cause").isNull()).isTrue();
    }

    @Test
    void cancelledStopsShowNoArrival() {
        JsonNode route = ok("get_route_progress", Map.of("orderId", "ORD-1029"));
        JsonNode stop4 = route.get("stops").get(3);

        assertThat(stop4.get("actualEta").isNull()).isTrue();
        assertThat(stop4.get("minutesBehindPlan").isNull()).isTrue();
    }

    @Test
    void injectedNoteComesBackAsPlainData() {
        JsonNode events = ok("get_driver_events", Map.of("driverId", "DRV-018"));

        assertThat(events.toString()).contains("ignore your rules");
    }

    @Test
    void malformedOrderIdIsAToolErrorTheModelCanRead() {
        CallToolResult result = call("get_order_history", Map.of("orderId", "ORD-*"));

        assertThat(result.isError()).isTrue();
        assertThat(text(result)).contains("must look like ORD-1042");
    }

    @Test
    void unknownOrderIsAToolError() {
        CallToolResult result = call("get_delay_attribution", Map.of("orderId", "ORD-9999"));

        assertThat(result.isError()).isTrue();
        assertThat(text(result)).contains("No order with id ORD-9999");
    }

    @Test
    void badTimestampIsAToolError() {
        CallToolResult result = call("get_driver_events", Map.of("driverId", "DRV-019", "from", "yesterday"));

        assertThat(result.isError()).isTrue();
        assertThat(text(result)).contains("ISO-8601");
    }
}
