package com.deskpilot.web;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.deskpilot.domain.Role;
import com.deskpilot.domain.User;
import com.deskpilot.repository.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/** Full HTTP flows through security, controllers, services and the database (H2). */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class TicketApiTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    @Autowired
    private UserRepository users;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private String farah;
    private String ravi;
    private String agent;

    @BeforeEach
    void setUp() throws Exception {
        users.save(new User("Farah Aziz", "farah@test.dev", passwordEncoder.encode("Password1"), Role.USER));
        users.save(new User("Ravi Kumar", "ravi@test.dev", passwordEncoder.encode("Password1"), Role.USER));
        users.save(new User("Daniel Lim", "daniel@test.dev", passwordEncoder.encode("Password1"), Role.AGENT));
        farah = login("farah@test.dev");
        ravi = login("ravi@test.dev");
        agent = login("daniel@test.dev");
    }

    @Test
    void requestsWithoutATokenAreRejected() throws Exception {
        mvc.perform(get("/api/tickets")).andExpect(status().isUnauthorized());
    }

    @Test
    void wrongPasswordIsRejected() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"farah@test.dev\",\"password\":\"wrong\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void registeringCreatesAUserAccount() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"New Person\",\"email\":\"new@test.dev\",\"password\":\"Password1\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.user.role").value("USER"))
                .andExpect(jsonPath("$.token").isNotEmpty());

        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Again\",\"email\":\"NEW@test.dev\",\"password\":\"Password1\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void newTicketIsTriagedAndAiDetailsAreHiddenFromTheRequester() throws Exception {
        mvc.perform(post("/api/tickets").header("Authorization", bearer(farah))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(ticket("VPN keeps disconnecting", "My VPN connection drops and I cannot work")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andExpect(jsonPath("$.category").value("NETWORK"))
                .andExpect(jsonPath("$.priority").value("HIGH"))
                .andExpect(jsonPath("$.ai").value(nullValue()));
    }

    @Test
    void agentSeesTheAiSuggestionAndStartingWorkAssignsThem() throws Exception {
        long id = createTicket(farah, "Forgot my password", "I am locked out of my account");

        mvc.perform(get("/api/tickets/" + id).header("Authorization", bearer(agent)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ai.suggestedReply").isNotEmpty())
                .andExpect(jsonPath("$.ai.provider").value("mock"));

        mvc.perform(patch("/api/tickets/" + id).header("Authorization", bearer(agent))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"IN_PROGRESS\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.assignee.name").value("Daniel Lim"));
    }

    @Test
    void usersOnlySeeTheirOwnTickets() throws Exception {
        long id = createTicket(farah, "Printer jammed", "The office printer has a paper jam");
        createTicket(ravi, "Laptop battery", "My laptop battery does not charge");

        mvc.perform(get("/api/tickets").header("Authorization", bearer(farah)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));
        mvc.perform(get("/api/tickets/" + id).header("Authorization", bearer(ravi)))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/tickets").header("Authorization", bearer(agent)))
                .andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    void usersCannotChangeTicketsOrSeeTheDashboard() throws Exception {
        long id = createTicket(farah, "Printer jammed", "The office printer has a paper jam");

        mvc.perform(patch("/api/tickets/" + id).header("Authorization", bearer(farah))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"RESOLVED\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/dashboard").header("Authorization", bearer(farah)))
                .andExpect(status().isForbidden());
    }

    @Test
    void invalidStatusChangesAreRefused() throws Exception {
        long id = createTicket(farah, "Printer jammed", "The office printer has a paper jam");
        setStatus(id, "CLOSED");

        mvc.perform(patch("/api/tickets/" + id).header("Authorization", bearer(agent))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"IN_PROGRESS\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void requesterCanCloseAResolvedTicketAndComment() throws Exception {
        long id = createTicket(farah, "Printer jammed", "The office printer has a paper jam");

        mvc.perform(post("/api/tickets/" + id + "/close").header("Authorization", bearer(farah)))
                .andExpect(status().isConflict());

        mvc.perform(post("/api/tickets/" + id + "/comments").header("Authorization", bearer(farah))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"body\":\"It is printer 3 on level 2.\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.comments", hasSize(1)))
                .andExpect(jsonPath("$.comments[0].fromStaff").value(false));

        setStatus(id, "IN_PROGRESS");
        setStatus(id, "RESOLVED");
        mvc.perform(post("/api/tickets/" + id + "/close").header("Authorization", bearer(farah)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CLOSED"));
    }

    @Test
    void dashboardCountsOpenTickets() throws Exception {
        createTicket(farah, "Phishing email", "I received a phishing email asking for my password");
        createTicket(ravi, "Printer jammed", "The office printer has a paper jam");

        mvc.perform(get("/api/dashboard").header("Authorization", bearer(agent)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.openTotal").value(2))
                .andExpect(jsonPath("$.unassignedOpen").value(2))
                .andExpect(jsonPath("$.openByPriority.URGENT").value(1));
    }

    @Test
    void invalidTicketsAreRejected() throws Exception {
        mvc.perform(post("/api/tickets").header("Authorization", bearer(farah))
                        .contentType(MediaType.APPLICATION_JSON).content(ticket("", "short")))
                .andExpect(status().isBadRequest());
    }

    private void setStatus(long id, String status) throws Exception {
        mvc.perform(patch("/api/tickets/" + id).header("Authorization", bearer(agent))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"" + status + "\"}"))
                .andExpect(status().isOk());
    }

    private long createTicket(String token, String title, String description) throws Exception {
        String body = mvc.perform(post("/api/tickets").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content(ticket(title, description)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return json.readTree(body).get("id").asLong();
    }

    private String ticket(String title, String description) throws Exception {
        return json.writeValueAsString(new java.util.LinkedHashMap<>(java.util.Map.of(
                "title", title, "description", description)));
    }

    private String login(String email) throws Exception {
        String body = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"Password1\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        JsonNode node = json.readTree(body);
        return node.get("token").asText();
    }

    private static String bearer(String token) {
        return "Bearer " + token;
    }
}
