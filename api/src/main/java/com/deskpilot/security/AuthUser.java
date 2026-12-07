package com.deskpilot.security;

import com.deskpilot.domain.Role;

/** The logged-in user, as seen by controllers through @AuthenticationPrincipal. */
public record AuthUser(Long id, String email, Role role) {

    public boolean isStaff() {
        return role.isStaff();
    }
}
