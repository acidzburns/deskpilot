package com.deskpilot.ai;

import com.deskpilot.domain.Category;
import com.deskpilot.domain.Priority;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;

/**
 * Calls any API that follows the OpenAI "chat completions" format: OpenAI, Google Gemini
 * (its OpenAI-compatible endpoint), Groq, a local Ollama server and others.
 * If the call fails or the answer cannot be read, it falls back to the rule-based triage,
 * so creating a ticket never fails because of the AI.
 */
public class OpenAiCompatibleTriageService implements TriageService {

    private static final Logger log = LoggerFactory.getLogger(OpenAiCompatibleTriageService.class);

    private static final String SYSTEM_PROMPT = """
            You are an IT helpdesk triage assistant. Read the support ticket and reply with JSON only:
            {"category": one of ACCOUNT_ACCESS, NETWORK, HARDWARE, SOFTWARE, OTHER,
             "priority": one of LOW, MEDIUM, HIGH, URGENT,
             "summary": one sentence under 25 words,
             "suggestedReply": a short, friendly first reply from IT Support to the requester, addressed by first name,
                               asking for any missing details. Do not promise fixes you cannot guarantee.}
            Use URGENT only for security incidents or outages affecting many people.
            """;

    private final RestClient restClient;
    private final String model;
    private final ObjectMapper objectMapper;
    private final TriageService fallback;

    public OpenAiCompatibleTriageService(RestClient restClient, String model, ObjectMapper objectMapper,
                                         TriageService fallback) {
        this.restClient = restClient;
        this.model = model;
        this.objectMapper = objectMapper;
        this.fallback = fallback;
    }

    @Override
    public TriageResult triage(String title, String description, String requesterFirstName) {
        try {
            Map<String, Object> request = Map.of(
                    "model", model,
                    "temperature", 0.2,
                    "response_format", Map.of("type", "json_object"),
                    "messages", List.of(
                            Map.of("role", "system", "content", SYSTEM_PROMPT),
                            Map.of("role", "user", "content",
                                    "Requester first name: " + requesterFirstName
                                            + "\nTitle: " + title
                                            + "\nDescription: " + description)));

            JsonNode response = restClient.post()
                    .uri("/chat/completions")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(request)
                    .retrieve()
                    .body(JsonNode.class);

            String content = response.path("choices").path(0).path("message").path("content").asText("");
            return parse(content);
        } catch (Exception e) {
            log.warn("AI triage failed, using rule-based fallback: {}", e.getMessage());
            TriageResult result = fallback.triage(title, description, requesterFirstName);
            return new TriageResult(result.category(), result.priority(), result.summary(),
                    result.suggestedReply(), "mock (AI unavailable)");
        }
    }

    TriageResult parse(String content) throws Exception {
        String json = stripCodeFences(content);
        JsonNode node = objectMapper.readTree(json);
        Category category = Category.valueOf(node.path("category").asText().trim().toUpperCase(Locale.ROOT));
        Priority priority = Priority.valueOf(node.path("priority").asText().trim().toUpperCase(Locale.ROOT));
        String summary = limit(node.path("summary").asText(""), 500);
        String reply = limit(node.path("suggestedReply").asText(""), 4000);
        if (reply.isBlank()) {
            throw new IllegalStateException("AI returned an empty reply");
        }
        return new TriageResult(category, priority, summary, reply, "llm:" + model);
    }

    private static String stripCodeFences(String text) {
        String trimmed = text.trim();
        if (trimmed.startsWith("```")) {
            int firstNewLine = trimmed.indexOf('\n');
            int lastFence = trimmed.lastIndexOf("```");
            if (firstNewLine > 0 && lastFence > firstNewLine) {
                return trimmed.substring(firstNewLine + 1, lastFence).trim();
            }
        }
        return trimmed;
    }

    private static String limit(String text, int max) {
        return text.length() <= max ? text : text.substring(0, max);
    }
}
