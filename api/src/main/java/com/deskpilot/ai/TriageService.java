package com.deskpilot.ai;

/**
 * Reads a ticket and suggests a category, a priority, a one-line summary and a draft reply.
 * Implementations: {@link MockTriageService} (rule-based, free, offline) and
 * {@link OpenAiCompatibleTriageService} (any OpenAI-compatible LLM API).
 */
public interface TriageService {

    TriageResult triage(String title, String description, String requesterFirstName);
}
