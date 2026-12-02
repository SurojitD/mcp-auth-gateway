package com.surojit.mcpgateway.toolserver.domain;

import java.util.Objects;

/** A driver. Names are invented; this is synthetic data only. */
public record Driver(String driverId, String name, Region region) {

    public Driver {
        Ids.require(driverId, Ids.DRIVER, "driverId");
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException(driverId + ": name must not be blank");
        }
        Objects.requireNonNull(region, "region must not be null");
    }
}
