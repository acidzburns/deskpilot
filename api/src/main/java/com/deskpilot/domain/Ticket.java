package com.deskpilot.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;

/**
 * A support ticket. Its fields only change through methods that enforce the rules,
 * so a ticket can never end up in an invalid state.
 */
@Entity
@Table(name = "tickets")
public class Ticket {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String title;

    @Column(nullable = false, length = 4000)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TicketStatus status;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Priority priority;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Category category;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "requester_id")
    private User requester;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assignee_id")
    private User assignee;

    /** What the AI suggested, kept separately so agents can see where the values came from. */
    @Column(length = 500)
    private String aiSummary;

    @Column(length = 4000)
    private String aiSuggestedReply;

    @Column(length = 50)
    private String aiProvider;

    @Column(nullable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    private Instant resolvedAt;

    protected Ticket() {
        // for JPA
    }

    public Ticket(String title, String description, User requester, Instant now) {
        this.title = title;
        this.description = description;
        this.requester = requester;
        this.status = TicketStatus.OPEN;
        this.priority = Priority.MEDIUM;
        this.category = Category.OTHER;
        this.createdAt = now;
        this.updatedAt = now;
    }

    /** Applies the AI triage result: category, priority, a short summary and a draft reply. */
    public void applyTriage(Category category, Priority priority, String summary, String suggestedReply,
                            String provider, Instant now) {
        this.category = category;
        this.priority = priority;
        this.aiSummary = summary;
        this.aiSuggestedReply = suggestedReply;
        this.aiProvider = provider;
        this.updatedAt = now;
    }

    public void changeStatus(TicketStatus next, Instant now) {
        if (next == status) {
            return;
        }
        if (!status.canMoveTo(next)) {
            throw new InvalidTicketStateException(
                    "A ticket that is " + status + " cannot move to " + next + ".");
        }
        this.status = next;
        this.resolvedAt = next == TicketStatus.RESOLVED ? now : (next == TicketStatus.CLOSED ? resolvedAt : null);
        this.updatedAt = now;
    }

    public void assignTo(User agent, Instant now) {
        if (status == TicketStatus.CLOSED) {
            throw new InvalidTicketStateException("A closed ticket cannot be reassigned.");
        }
        if (agent != null && !agent.getRole().isStaff()) {
            throw new IllegalArgumentException("Tickets can only be assigned to agents or admins.");
        }
        this.assignee = agent;
        this.updatedAt = now;
    }

    public void changePriority(Priority priority, Instant now) {
        this.priority = priority;
        this.updatedAt = now;
    }

    public void changeCategory(Category category, Instant now) {
        this.category = category;
        this.updatedAt = now;
    }

    public void touch(Instant now) {
        this.updatedAt = now;
    }

    public boolean isRequestedBy(Long userId) {
        return requester.getId().equals(userId);
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public TicketStatus getStatus() {
        return status;
    }

    public Priority getPriority() {
        return priority;
    }

    public Category getCategory() {
        return category;
    }

    public User getRequester() {
        return requester;
    }

    public User getAssignee() {
        return assignee;
    }

    public String getAiSummary() {
        return aiSummary;
    }

    public String getAiSuggestedReply() {
        return aiSuggestedReply;
    }

    public String getAiProvider() {
        return aiProvider;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public Instant getResolvedAt() {
        return resolvedAt;
    }
}
