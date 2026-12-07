package com.deskpilot.service;

import static com.deskpilot.repository.TicketSpecifications.assignedTo;
import static com.deskpilot.repository.TicketSpecifications.hasCategory;
import static com.deskpilot.repository.TicketSpecifications.hasPriority;
import static com.deskpilot.repository.TicketSpecifications.hasStatus;
import static com.deskpilot.repository.TicketSpecifications.requestedBy;
import static com.deskpilot.repository.TicketSpecifications.titleContains;

import com.deskpilot.ai.TriageResult;
import com.deskpilot.ai.TriageService;
import com.deskpilot.domain.Category;
import com.deskpilot.domain.Comment;
import com.deskpilot.domain.Priority;
import com.deskpilot.domain.Ticket;
import com.deskpilot.domain.TicketStatus;
import com.deskpilot.domain.User;
import com.deskpilot.repository.CommentRepository;
import com.deskpilot.repository.TicketRepository;
import com.deskpilot.repository.UserRepository;
import com.deskpilot.security.AuthUser;
import com.deskpilot.web.dto.TicketDtos.AiTriageResponse;
import com.deskpilot.web.dto.TicketDtos.CommentResponse;
import com.deskpilot.web.dto.TicketDtos.CreateTicketRequest;
import com.deskpilot.web.dto.TicketDtos.DashboardResponse;
import com.deskpilot.web.dto.TicketDtos.PersonResponse;
import com.deskpilot.web.dto.TicketDtos.TicketDetail;
import com.deskpilot.web.dto.TicketDtos.TicketSummary;
import com.deskpilot.web.dto.TicketDtos.UpdateTicketRequest;
import java.time.Clock;
import java.time.Instant;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TicketService {

    private final TicketRepository tickets;
    private final CommentRepository comments;
    private final UserRepository users;
    private final TriageService triage;
    private final Clock clock;

    public TicketService(TicketRepository tickets, CommentRepository comments, UserRepository users,
                         TriageService triage, Clock clock) {
        this.tickets = tickets;
        this.comments = comments;
        this.users = users;
        this.triage = triage;
        this.clock = clock;
    }

    /** Creates a ticket and lets the AI set its category, priority and a draft reply. */
    @Transactional
    public TicketDetail create(AuthUser me, CreateTicketRequest request) {
        User requester = loadUser(me.id());
        Instant now = clock.instant();
        Ticket ticket = new Ticket(request.title().trim(), request.description().trim(), requester, now);
        applyTriage(ticket, now);
        tickets.save(ticket);
        return toDetail(ticket, me);
    }

    /** Users only see their own tickets; agents and admins see all of them. */
    @Transactional(readOnly = true)
    public List<TicketSummary> list(AuthUser me, TicketStatus status, Priority priority, Category category,
                                    boolean assignedToMe, String search) {
        Specification<Ticket> spec = Specification.allOf(
                me.isStaff() ? null : requestedBy(me.id()),
                assignedToMe ? assignedTo(me.id()) : null,
                hasStatus(status),
                hasPriority(priority),
                hasCategory(category),
                titleContains(search));
        return tickets.findAll(spec, Sort.by(Sort.Direction.DESC, "createdAt")).stream()
                .map(TicketSummary::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public TicketDetail get(AuthUser me, Long ticketId) {
        return toDetail(loadVisibleTicket(me, ticketId), me);
    }

    /** Agent or admin changes status, priority, category or assignee. */
    @Transactional
    public TicketDetail update(AuthUser me, Long ticketId, UpdateTicketRequest request) {
        requireStaff(me);
        Ticket ticket = loadTicket(ticketId);
        Instant now = clock.instant();

        if (Boolean.TRUE.equals(request.unassign())) {
            ticket.assignTo(null, now);
        } else if (request.assigneeId() != null) {
            ticket.assignTo(loadUser(request.assigneeId()), now);
        }
        if (request.priority() != null) {
            ticket.changePriority(request.priority(), now);
        }
        if (request.category() != null) {
            ticket.changeCategory(request.category(), now);
        }
        if (request.status() != null) {
            // Starting work on an unassigned ticket assigns it to whoever started it.
            if (request.status() == TicketStatus.IN_PROGRESS && ticket.getAssignee() == null) {
                ticket.assignTo(loadUser(me.id()), now);
            }
            ticket.changeStatus(request.status(), now);
        }
        return toDetail(ticket, me);
    }

    /** The requester can close their own ticket once it has been resolved. */
    @Transactional
    public TicketDetail closeByRequester(AuthUser me, Long ticketId) {
        Ticket ticket = loadVisibleTicket(me, ticketId);
        if (!ticket.isRequestedBy(me.id()) && !me.isStaff()) {
            throw new ForbiddenException("Only the requester can close this ticket.");
        }
        if (ticket.getStatus() != TicketStatus.RESOLVED) {
            throw new ConflictException("Only a resolved ticket can be closed.");
        }
        ticket.changeStatus(TicketStatus.CLOSED, clock.instant());
        return toDetail(ticket, me);
    }

    @Transactional
    public TicketDetail addComment(AuthUser me, Long ticketId, String body) {
        Ticket ticket = loadVisibleTicket(me, ticketId);
        if (ticket.getStatus() == TicketStatus.CLOSED) {
            throw new ConflictException("You cannot comment on a closed ticket.");
        }
        Instant now = clock.instant();
        comments.save(new Comment(ticket, loadUser(me.id()), body.trim(), now));
        ticket.touch(now);
        return toDetail(ticket, me);
    }

    /** Runs the AI again, for example after the requester has added more details. */
    @Transactional
    public TicketDetail retriage(AuthUser me, Long ticketId) {
        requireStaff(me);
        Ticket ticket = loadTicket(ticketId);
        applyTriage(ticket, clock.instant());
        return toDetail(ticket, me);
    }

    @Transactional(readOnly = true)
    public DashboardResponse dashboard(AuthUser me) {
        requireStaff(me);
        Map<TicketStatus, Long> byStatus = countsFor(TicketStatus.class, tickets.countByStatus());
        Map<Category, Long> byCategory = countsFor(Category.class, tickets.countOpenByCategory());
        Map<Priority, Long> byPriority = countsFor(Priority.class, tickets.countOpenByPriority());
        long openTotal = byStatus.get(TicketStatus.OPEN) + byStatus.get(TicketStatus.IN_PROGRESS)
                + byStatus.get(TicketStatus.RESOLVED);
        return new DashboardResponse(byStatus, byCategory, byPriority, tickets.countUnassignedOpen(), openTotal);
    }

    private void applyTriage(Ticket ticket, Instant now) {
        TriageResult result = triage.triage(ticket.getTitle(), ticket.getDescription(),
                ticket.getRequester().getFirstName());
        ticket.applyTriage(result.category(), result.priority(), result.summary(), result.suggestedReply(),
                result.provider(), now);
    }

    private static <E extends Enum<E>> Map<E, Long> countsFor(Class<E> type, List<Object[]> rows) {
        Map<E, Long> counts = new EnumMap<>(type);
        for (E value : type.getEnumConstants()) {
            counts.put(value, 0L);
        }
        for (Object[] row : rows) {
            counts.put(type.cast(row[0]), ((Number) row[1]).longValue());
        }
        return counts;
    }

    private TicketDetail toDetail(Ticket t, AuthUser me) {
        AiTriageResponse ai = me.isStaff()
                ? new AiTriageResponse(t.getAiSummary(), t.getAiSuggestedReply(), t.getAiProvider())
                : null;
        Set<TicketStatus> next = me.isStaff() ? t.getStatus().allowedNext() : EnumSet.noneOf(TicketStatus.class);
        List<CommentResponse> thread = t.getId() == null ? List.of()
                : comments.findByTicketIdOrderByCreatedAtAsc(t.getId()).stream().map(CommentResponse::from).toList();
        return new TicketDetail(t.getId(), t.getTitle(), t.getDescription(), t.getStatus(), t.getPriority(),
                t.getCategory(), PersonResponse.from(t.getRequester()), PersonResponse.from(t.getAssignee()),
                t.getCreatedAt(), t.getUpdatedAt(), t.getResolvedAt(), next, ai, thread);
    }

    private Ticket loadVisibleTicket(AuthUser me, Long ticketId) {
        Ticket ticket = loadTicket(ticketId);
        if (!me.isStaff() && !ticket.isRequestedBy(me.id())) {
            // Same answer as "not found", so users cannot discover other people's ticket ids.
            throw new NotFoundException("Ticket " + ticketId + " not found.");
        }
        return ticket;
    }

    private Ticket loadTicket(Long ticketId) {
        return tickets.findById(ticketId)
                .orElseThrow(() -> new NotFoundException("Ticket " + ticketId + " not found."));
    }

    private User loadUser(Long userId) {
        return users.findById(userId)
                .orElseThrow(() -> new NotFoundException("User " + userId + " not found."));
    }

    private static void requireStaff(AuthUser me) {
        if (!me.isStaff()) {
            throw new ForbiddenException("Only agents and admins can do this.");
        }
    }
}
