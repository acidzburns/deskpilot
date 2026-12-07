package com.deskpilot.config;

import com.deskpilot.domain.Role;
import com.deskpilot.domain.TicketStatus;
import com.deskpilot.domain.User;
import com.deskpilot.repository.UserRepository;
import com.deskpilot.security.AuthUser;
import com.deskpilot.service.TicketService;
import com.deskpilot.web.dto.TicketDtos.CreateTicketRequest;
import com.deskpilot.web.dto.TicketDtos.UpdateTicketRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Creates demo accounts and a few tickets the first time the app starts on an empty database. */
@Component
@Profile("!test")
public class DemoDataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final TicketService tickets;

    public DemoDataSeeder(UserRepository users, PasswordEncoder passwordEncoder, TicketService tickets) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.tickets = tickets;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (users.count() > 0) {
            return;
        }
        User admin = save("Aisyah Karim", "admin@deskpilot.dev", "Admin@12345", Role.ADMIN);
        User agent = save("Daniel Lim", "agent@deskpilot.dev", "Agent@12345", Role.AGENT);
        User user = save("Farah Aziz", "user@deskpilot.dev", "User@12345", Role.USER);
        User user2 = save("Ravi Kumar", "ravi@deskpilot.dev", "User@12345", Role.USER);

        AuthUser farah = as(user);
        AuthUser ravi = as(user2);
        AuthUser daniel = as(agent);

        var vpn = tickets.create(farah, new CreateTicketRequest("VPN keeps disconnecting",
                "My VPN connection drops every 10 minutes when I work from home, so I cannot work on the "
                        + "finance system. It started after yesterday's update."));
        tickets.create(farah, new CreateTicketRequest("Forgot my password",
                "I am locked out of my account after entering the wrong password three times. Please help me log in."));
        var laptop = tickets.create(ravi, new CreateTicketRequest("Laptop battery not charging",
                "My laptop battery stays at 0% even when the charger is plugged in. I have a client meeting "
                        + "on Friday."));
        tickets.create(ravi, new CreateTicketRequest("Suspicious email asking for my login",
                "I received a phishing email pretending to be IT and asking for my password. I did not click "
                        + "the link. Is this a security issue?"));
        tickets.create(ravi, new CreateTicketRequest("How do I install Python?",
                "Question: how do I install Python on my work laptop for a data course? Not urgent."));

        tickets.update(daniel, vpn.id(), new UpdateTicketRequest(TicketStatus.IN_PROGRESS, null, null, null, null));
        tickets.addComment(daniel, vpn.id(), "Hi Farah, we are checking the VPN gateway logs now. "
                + "Could you tell us which Wi-Fi network you use at home?");
        tickets.update(daniel, laptop.id(), new UpdateTicketRequest(TicketStatus.IN_PROGRESS, null, null, null, null));
        tickets.update(daniel, laptop.id(), new UpdateTicketRequest(TicketStatus.RESOLVED, null, null, null, null));
        tickets.addComment(daniel, laptop.id(), "We replaced the charger. Please confirm it charges now.");

        log.info("Demo data created. Log in as {}, {} or {}", admin.getEmail(), agent.getEmail(), user.getEmail());
    }

    private User save(String name, String email, String password, Role role) {
        return users.save(new User(name, email, passwordEncoder.encode(password), role));
    }

    private static AuthUser as(User user) {
        return new AuthUser(user.getId(), user.getEmail(), user.getRole());
    }
}
