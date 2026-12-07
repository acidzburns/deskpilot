package com.deskpilot.ai;

import com.deskpilot.domain.Category;
import com.deskpilot.domain.Priority;

/** What the AI decides about a new ticket. */
public record TriageResult(Category category, Priority priority, String summary, String suggestedReply,
                           String provider) {
}
