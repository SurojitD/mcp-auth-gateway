package com.surojit.mcpgateway.toolserver.data;

import com.surojit.mcpgateway.toolserver.domain.OrderStatus;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Builds the synthetic world once at startup and shares it as a bean. */
@Configuration
class SyntheticDataConfig {

    private static final Logger log = LoggerFactory.getLogger(SyntheticDataConfig.class);

    @Bean
    SyntheticWorld syntheticWorld(@Value("${toolserver.data.seed:42}") long seed) {
        SyntheticWorld world = new ScenarioGenerator(seed).generate(Scenarios.DEFAULT);
        Map<OrderStatus, Long> byStatus = world.orders().stream()
                .collect(Collectors.groupingBy(o -> o.status(), TreeMap::new, Collectors.counting()));
        log.info("Synthetic world (seed {}): {} orders on {} routes, {} driver events; {}",
                seed, world.orders().size(), world.routes().size(), world.driverEvents().size(), byStatus);
        return world;
    }
}
