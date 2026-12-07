package com.deskpilot.web.dto;

import com.deskpilot.domain.Category;
import com.deskpilot.domain.Comment;
import com.deskpilot.domain.Priority;
import com.deskpilot.domain.Ticket;
import com.deskpilot.domain.TicketStatus;
import com.deskpilot.domain.User;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class TicketDtos {

    private TicketDtos() {
    }

    public record CreateTicketRequest(
            @NotBlank @Size(min = 5, max = 150) String title,
            @NotBlank @Size(min = 10, max = 4000) String description) {
    }

    /** Fields an agent can change. Any field left null is not changed. */
    public record UpdateTicketRequest(TicketStatus status, Priority priority, Category category, Long assigneeId,
                                      Boolean unassign) {
    }

    public record CommentRequest(@NotBlank @Size(max = 4000) String body) {
    }

    public record PersonResponse(Long id, String name) {

        public static PersonResponse from(User user) {
            return user == null ? null : new PersonResponse(user.getId(), user.getName());
        }
    }

    public record TicketSummary(Long id, String title, TicketStatus status, Priority priority, Category category,
                                PersonResponse requester, PersonResponse assignee, Instant createdAt,
                                Instant updatedAt) {

        public static TicketSummary from(Ticket t) {
            return new TicketSummary(t.getId(), t.getTitle(), t.getStatus(), t.getPriority(), t.getCategory(),
                    PersonResponse.from(t.getRequester()), PersonResponse.from(t.getAssignee()),
                    t.getCreatedAt(), t.getUpdatedAt());
        }
    }

    public record CommentResponse(Long id, PersonResponse author, boolean fromStaff, String body, Instant createdAt) {

        public static CommentResponse from(Comment c) {
            return new CommentResponse(c.getId(), PersonResponse.from(c.getAuthor()),
                    c.getAuthor().getRole().isStaff(), c.getBody(), c.getCreatedAt());
        }
    }

    /** The AI's suggestions are only shown to agents and admins. */
    public record AiTriageResponse(String summary, String suggestedReply, String provider) {
    }

    public record TicketDetail(Long id, String title, String description, TicketStatus status, Priority priority,
                               Category category, PersonResponse requester, PersonResponse assignee,
                               Instant createdAt, Instant updatedAt, Instant resolvedAt,
                               Set<TicketStatus> allowedNextStatuses, AiTriageResponse ai,
                               List<CommentResponse> comments) {
    }

    public record DashboardResponse(Map<TicketStatus, Long> byStatus, Map<Category, Long> openByCategory,
                                    Map<Priority, Long> openByPriority, long unassignedOpen, long openTotal) {
    }
}
