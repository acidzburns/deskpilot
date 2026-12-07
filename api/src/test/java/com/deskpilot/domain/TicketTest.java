package com.deskpilot.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class TicketTest {

    private static final Instant NOW = Instant.parse("2027-03-15T09:00:00Z");

    private User requester;
    private User agent;
    private Ticket ticket;

    @BeforeEach
    void setUp() {
        requester = new User("Farah Aziz", "farah@test.dev", "hash", Role.USER);
        agent = new User("Daniel Lim", "daniel@test.dev", "hash", Role.AGENT);
        ticket = new Ticket("VPN keeps disconnecting", "It drops every 10 minutes.", requester, NOW);
    }

    @Test
    void newTicketIsOpenAndUnassigned() {
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.OPEN);
        assertThat(ticket.getAssignee()).isNull();
        assertThat(ticket.getPriority()).isEqualTo(Priority.MEDIUM);
    }

    @Test
    void followsTheNormalLifecycle() {
        ticket.changeStatus(TicketStatus.IN_PROGRESS, NOW);
        ticket.changeStatus(TicketStatus.RESOLVED, NOW.plusSeconds(60));
        assertThat(ticket.getResolvedAt()).isEqualTo(NOW.plusSeconds(60));

        ticket.changeStatus(TicketStatus.CLOSED, NOW.plusSeconds(120));
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.CLOSED);
        assertThat(ticket.getResolvedAt()).isEqualTo(NOW.plusSeconds(60));
    }

    @Test
    void reopeningAResolvedTicketClearsResolvedAt() {
        ticket.changeStatus(TicketStatus.RESOLVED, NOW);
        ticket.changeStatus(TicketStatus.IN_PROGRESS, NOW.plusSeconds(60));
        assertThat(ticket.getResolvedAt()).isNull();
    }

    @Test
    void closedTicketCannotMoveAgain() {
        ticket.changeStatus(TicketStatus.CLOSED, NOW);
        assertThatThrownBy(() -> ticket.changeStatus(TicketStatus.IN_PROGRESS, NOW))
                .isInstanceOf(InvalidTicketStateException.class);
    }

    @Test
    void inProgressCannotJumpStraightToClosed() {
        ticket.changeStatus(TicketStatus.IN_PROGRESS, NOW);
        assertThatThrownBy(() -> ticket.changeStatus(TicketStatus.CLOSED, NOW))
                .isInstanceOf(InvalidTicketStateException.class);
    }

    @Test
    void canOnlyBeAssignedToStaff() {
        ticket.assignTo(agent, NOW);
        assertThat(ticket.getAssignee()).isEqualTo(agent);

        assertThatThrownBy(() -> ticket.assignTo(requester, NOW))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
