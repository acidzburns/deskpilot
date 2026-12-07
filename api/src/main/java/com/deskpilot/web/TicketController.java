package com.deskpilot.web;

import com.deskpilot.domain.Category;
import com.deskpilot.domain.Priority;
import com.deskpilot.domain.TicketStatus;
import com.deskpilot.security.AuthUser;
import com.deskpilot.service.TicketService;
import com.deskpilot.web.dto.TicketDtos.CommentRequest;
import com.deskpilot.web.dto.TicketDtos.CreateTicketRequest;
import com.deskpilot.web.dto.TicketDtos.TicketDetail;
import com.deskpilot.web.dto.TicketDtos.TicketSummary;
import com.deskpilot.web.dto.TicketDtos.UpdateTicketRequest;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/tickets")
public class TicketController {

    private final TicketService ticketService;

    public TicketController(TicketService ticketService) {
        this.ticketService = ticketService;
    }

    @GetMapping
    public List<TicketSummary> list(@AuthenticationPrincipal AuthUser me,
                                    @RequestParam(required = false) TicketStatus status,
                                    @RequestParam(required = false) Priority priority,
                                    @RequestParam(required = false) Category category,
                                    @RequestParam(defaultValue = "false") boolean assignedToMe,
                                    @RequestParam(required = false) String q) {
        return ticketService.list(me, status, priority, category, assignedToMe, q);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TicketDetail create(@AuthenticationPrincipal AuthUser me, @Valid @RequestBody CreateTicketRequest request) {
        return ticketService.create(me, request);
    }

    @GetMapping("/{id}")
    public TicketDetail get(@AuthenticationPrincipal AuthUser me, @PathVariable Long id) {
        return ticketService.get(me, id);
    }

    @PatchMapping("/{id}")
    public TicketDetail update(@AuthenticationPrincipal AuthUser me, @PathVariable Long id,
                               @RequestBody UpdateTicketRequest request) {
        return ticketService.update(me, id, request);
    }

    @PostMapping("/{id}/close")
    public TicketDetail close(@AuthenticationPrincipal AuthUser me, @PathVariable Long id) {
        return ticketService.closeByRequester(me, id);
    }

    @PostMapping("/{id}/comments")
    @ResponseStatus(HttpStatus.CREATED)
    public TicketDetail comment(@AuthenticationPrincipal AuthUser me, @PathVariable Long id,
                                @Valid @RequestBody CommentRequest request) {
        return ticketService.addComment(me, id, request.body());
    }

    @PostMapping("/{id}/retriage")
    public TicketDetail retriage(@AuthenticationPrincipal AuthUser me, @PathVariable Long id) {
        return ticketService.retriage(me, id);
    }
}
