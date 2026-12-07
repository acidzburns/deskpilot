package com.deskpilot.repository;

import com.deskpilot.domain.Category;
import com.deskpilot.domain.Priority;
import com.deskpilot.domain.Ticket;
import com.deskpilot.domain.TicketStatus;
import org.springframework.data.jpa.domain.Specification;

/** Small building blocks for the ticket list filters. Each returns null when the filter is not used. */
public final class TicketSpecifications {

    private TicketSpecifications() {
    }

    public static Specification<Ticket> requestedBy(Long userId) {
        return userId == null ? null : (root, query, cb) -> cb.equal(root.get("requester").get("id"), userId);
    }

    public static Specification<Ticket> assignedTo(Long userId) {
        return userId == null ? null : (root, query, cb) -> cb.equal(root.get("assignee").get("id"), userId);
    }

    public static Specification<Ticket> hasStatus(TicketStatus status) {
        return status == null ? null : (root, query, cb) -> cb.equal(root.get("status"), status);
    }

    public static Specification<Ticket> hasPriority(Priority priority) {
        return priority == null ? null : (root, query, cb) -> cb.equal(root.get("priority"), priority);
    }

    public static Specification<Ticket> hasCategory(Category category) {
        return category == null ? null : (root, query, cb) -> cb.equal(root.get("category"), category);
    }

    public static Specification<Ticket> titleContains(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        String pattern = "%" + text.trim().toLowerCase() + "%";
        return (root, query, cb) -> cb.like(cb.lower(root.get("title")), pattern);
    }
}
