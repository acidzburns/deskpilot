package com.deskpilot.domain;

/** USER raises tickets, AGENT works on them, ADMIN does both and sees everything. */
public enum Role {
    USER,
    AGENT,
    ADMIN;

    public boolean isStaff() {
        return this == AGENT || this == ADMIN;
    }
}
