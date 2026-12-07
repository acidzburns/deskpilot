package com.deskpilot.ai;

import static org.assertj.core.api.Assertions.assertThat;

import com.deskpilot.domain.Category;
import com.deskpilot.domain.Priority;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

class OpenAiCompatibleTriageServiceTest {

    private final OpenAiCompatibleTriageService service = new OpenAiCompatibleTriageService(
            RestClient.builder().baseUrl("http://localhost:1").build(), "test-model", new ObjectMapper(),
            new MockTriageService());

    @Test
    void readsTheJsonAnswer() throws Exception {
        TriageResult result = service.parse("""
                {"category": "network", "priority": "HIGH", "summary": "VPN drops",
                 "suggestedReply": "Hi Farah, we are on it."}
                """);
        assertThat(result.category()).isEqualTo(Category.NETWORK);
        assertThat(result.priority()).isEqualTo(Priority.HIGH);
        assertThat(result.provider()).isEqualTo("llm:test-model");
    }

    @Test
    void acceptsAnswersWrappedInCodeFences() throws Exception {
        TriageResult result = service.parse("""
                ```json
                {"category": "HARDWARE", "priority": "LOW", "summary": "s", "suggestedReply": "r"}
                ```
                """);
        assertThat(result.category()).isEqualTo(Category.HARDWARE);
    }

    @Test
    void fallsBackToRulesWhenTheApiIsUnreachable() {
        TriageResult result = service.triage("Forgot my password", "I am locked out", "Farah");
        assertThat(result.category()).isEqualTo(Category.ACCOUNT_ACCESS);
        assertThat(result.provider()).isEqualTo("mock (AI unavailable)");
    }
}
