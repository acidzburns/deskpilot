package com.deskpilot.web;

import com.deskpilot.security.AuthUser;
import com.deskpilot.service.AuthService;
import com.deskpilot.service.TicketService;
import com.deskpilot.web.dto.AuthDtos.UserResponse;
import com.deskpilot.web.dto.TicketDtos.DashboardResponse;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
@PreAuthorize("hasAnyRole('AGENT','ADMIN')")
public class StaffController {

    private final TicketService ticketService;
    private final AuthService authService;

    public StaffController(TicketService ticketService, AuthService authService) {
        this.ticketService = ticketService;
        this.authService = authService;
    }

    @GetMapping("/dashboard")
    public DashboardResponse dashboard(@AuthenticationPrincipal AuthUser me) {
        return ticketService.dashboard(me);
    }

    @GetMapping("/staff")
    public List<UserResponse> staff() {
        return authService.staff();
    }
}
