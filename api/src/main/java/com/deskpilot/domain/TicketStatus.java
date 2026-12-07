package com.deskpilot.domain;

import java.util.EnumSet;
import java.util.Set;

/**
 * Ticket lifecycle: OPEN -> IN_PROGRESS -> RESOLVED -> CLOSED.
 * A resolved ticket can be reopened (back to IN_PROGRESS). A closed ticket is final.
 */
public enum TicketStatus {
    OPEN,
    IN_PROGRESS,
    RESOLVED,
    CLOSED;

    public Set<TicketStatus> allowedNext() {
        return switch (this) {
            case OPEN -> EnumSet.of(IN_PROGRESS, RESOLVED, CLOSED);
            case IN_PROGRESS -> EnumSet.of(RESOLVED, OPEN);
            case RESOLVED -> EnumSet.of(CLOSED, IN_PROGRESS);
            case CLOSED -> EnumSet.noneOf(TicketStatus.class);
        };
    }

    public boolean canMoveTo(TicketStatus next) {
        return allowedNext().contains(next);
    }
}
