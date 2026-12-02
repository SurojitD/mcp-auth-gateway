package com.surojit.mcpgateway.toolserver.domain;

/** Delivery regions. The gateway's region check (check 5) compares these to the user's {@code region} claim. */
public enum Region {
    PHX,
    SEA,
    SFO
}
