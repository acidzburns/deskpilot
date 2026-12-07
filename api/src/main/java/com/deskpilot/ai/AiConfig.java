package com.deskpilot.ai;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/**
 * Picks the AI provider from configuration:
 *   deskpilot.ai.provider=mock    (default, no API key needed)
 *   deskpilot.ai.provider=openai  (any OpenAI-compatible API, set base-url, api-key and model)
 */
@Configuration
public class AiConfig {

    private static final Logger log = LoggerFactory.getLogger(AiConfig.class);

    @Bean
    TriageService triageService(@Value("${deskpilot.ai.provider:mock}") String provider,
                                @Value("${deskpilot.ai.base-url:https://api.openai.com/v1}") String baseUrl,
                                @Value("${deskpilot.ai.api-key:}") String apiKey,
                                @Value("${deskpilot.ai.model:gpt-4o-mini}") String model,
                                ObjectMapper objectMapper) {
        MockTriageService mock = new MockTriageService();
        if (!"openai".equalsIgnoreCase(provider)) {
            log.info("AI triage: using the built-in rule-based provider (mock)");
            return mock;
        }
        if (apiKey.isBlank()) {
            log.warn("AI triage: provider is 'openai' but no API key is set, using mock instead");
            return mock;
        }

        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(5));
        requestFactory.setReadTimeout(Duration.ofSeconds(20));

        RestClient client = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(requestFactory)
                .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey)
                .build();
        log.info("AI triage: using OpenAI-compatible API at {} with model {}", baseUrl, model);
        return new OpenAiCompatibleTriageService(client, model, objectMapper, mock);
    }
}
