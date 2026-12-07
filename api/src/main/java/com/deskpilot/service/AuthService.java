package com.deskpilot.service;

import com.deskpilot.domain.Role;
import com.deskpilot.domain.User;
import com.deskpilot.repository.UserRepository;
import com.deskpilot.security.JwtService;
import com.deskpilot.web.dto.AuthDtos.AuthResponse;
import com.deskpilot.web.dto.AuthDtos.LoginRequest;
import com.deskpilot.web.dto.AuthDtos.RegisterRequest;
import com.deskpilot.web.dto.AuthDtos.UserResponse;
import java.util.List;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UserRepository users, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    /** Anyone can sign up, always as a USER. Agents and admins are created by the seeder or an admin. */
    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (users.existsByEmailIgnoreCase(request.email())) {
            throw new ConflictException("An account with this email already exists.");
        }
        User user = users.save(new User(request.name().trim(), request.email().trim(),
                passwordEncoder.encode(request.password()), Role.USER));
        return new AuthResponse(jwtService.createToken(user), UserResponse.from(user));
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        User user = users.findByEmailIgnoreCase(request.email().trim())
                .filter(u -> passwordEncoder.matches(request.password(), u.getPasswordHash()))
                .orElseThrow(() -> new BadCredentialsException("Wrong email or password."));
        return new AuthResponse(jwtService.createToken(user), UserResponse.from(user));
    }

    @Transactional(readOnly = true)
    public UserResponse me(Long userId) {
        return users.findById(userId).map(UserResponse::from)
                .orElseThrow(() -> new NotFoundException("User not found."));
    }

    @Transactional(readOnly = true)
    public List<UserResponse> staff() {
        return users.findByRoleInOrderByNameAsc(List.of(Role.AGENT, Role.ADMIN)).stream()
                .map(UserResponse::from)
                .toList();
    }

    public static class BadCredentialsException extends RuntimeException {

        public BadCredentialsException(String message) {
            super(message);
        }
    }
}
