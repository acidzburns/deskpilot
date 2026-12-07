package com.deskpilot.ai;

import com.deskpilot.domain.Category;
import com.deskpilot.domain.Priority;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Rule-based triage that needs no API key. It scores each category by keywords
 * and picks a priority from urgency words. Good enough for a demo, and the
 * fallback when a real AI provider is down.
 */
public class MockTriageService implements TriageService {

    public static final String PROVIDER = "mock";

    private static final Map<Category, List<String>> CATEGORY_KEYWORDS = new LinkedHashMap<>();

    static {
        CATEGORY_KEYWORDS.put(Category.ACCOUNT_ACCESS, List.of(
                "password", "login", "log in", "sign in", "locked", "account", "2fa", "mfa", "otp", "access", "permission"));
        CATEGORY_KEYWORDS.put(Category.NETWORK, List.of(
                "wifi", "wi-fi", "vpn", "internet", "network", "connection", "ethernet", "dns", "slow connection"));
        CATEGORY_KEYWORDS.put(Category.HARDWARE, List.of(
                "laptop", "printer", "monitor", "screen", "keyboard", "mouse", "battery", "charger", "headset", "broken"));
        CATEGORY_KEYWORDS.put(Category.SOFTWARE, List.of(
                "install", "software", "error", "crash", "update", "excel", "outlook", "teams", "word", "app", "license"));
    }

    private static final List<String> URGENT_WORDS = List.of(
            "security", "breach", "hacked", "phishing", "virus", "ransomware", "data leak");
    private static final List<String> HIGH_WORDS = List.of(
            "urgent", "asap", "down", "outage", "cannot work", "can't work", "blocked", "deadline", "everyone", "all users");
    private static final List<String> LOW_WORDS = List.of(
            "question", "how do i", "how to", "request", "when you have time", "not urgent", "minor");

    @Override
    public TriageResult triage(String title, String description, String requesterFirstName) {
        String text = (title + " " + description).toLowerCase(Locale.ROOT);
        Category category = pickCategory(text);
        Priority priority = pickPriority(text);
        String summary = summarise(title, category, priority);
        String reply = draftReply(category, priority, requesterFirstName);
        return new TriageResult(category, priority, summary, reply, PROVIDER);
    }

    static Category pickCategory(String text) {
        Category best = Category.OTHER;
        int bestScore = 0;
        for (Map.Entry<Category, List<String>> entry : CATEGORY_KEYWORDS.entrySet()) {
            int score = 0;
            for (String keyword : entry.getValue()) {
                if (containsWord(text, keyword)) {
                    score++;
                }
            }
            if (score > bestScore) {
                best = entry.getKey();
                bestScore = score;
            }
        }
        return best;
    }

    static Priority pickPriority(String text) {
        if (containsAny(text, URGENT_WORDS)) {
            return Priority.URGENT;
        }
        if (containsAny(text, HIGH_WORDS)) {
            return Priority.HIGH;
        }
        if (containsAny(text, LOW_WORDS)) {
            return Priority.LOW;
        }
        return Priority.MEDIUM;
    }

    private static boolean containsAny(String text, List<String> words) {
        return words.stream().anyMatch(word -> containsWord(text, word));
    }

    /** Whole-word match (plurals allowed), so "word" does not match "password" and "down" not "download". */
    static boolean containsWord(String text, String word) {
        return Pattern.compile("\\b" + Pattern.quote(word) + "(s|es)?\\b").matcher(text).find();
    }

    private static String summarise(String title, Category category, Priority priority) {
        return priority + " " + category.name().replace('_', ' ').toLowerCase(Locale.ROOT) + " issue: " + title;
    }

    private static String draftReply(Category category, Priority priority, String firstName) {
        String greeting = "Hi " + firstName + ",\n\nThanks for reaching out. ";
        String body = switch (category) {
            case ACCOUNT_ACCESS -> "It looks like you are having trouble accessing your account. "
                    + "Could you confirm the exact error message you see? If your account is locked, "
                    + "we can reset it for you once we have verified your identity.";
            case NETWORK -> "It sounds like a network or connection problem. Could you tell us whether you are "
                    + "in the office or working remotely, and whether other websites load? "
                    + "Restarting your router or reconnecting to the VPN often helps in the meantime.";
            case HARDWARE -> "It sounds like a hardware issue. Could you share the device's asset tag and a photo "
                    + "or description of the problem? If it is not usable, we can arrange a replacement.";
            case SOFTWARE -> "It looks like a software issue. Could you send a screenshot of any error message and "
                    + "tell us which version you are using? Restarting the application often fixes it in the meantime.";
            case OTHER -> "We have received your request. Could you share a few more details so we can direct it "
                    + "to the right team?";
        };
        String urgency = (priority == Priority.URGENT || priority == Priority.HIGH)
                ? "\n\nWe have marked this as " + priority.name().toLowerCase(Locale.ROOT) + " priority and will look at it shortly."
                : "";
        return greeting + body + urgency + "\n\nBest regards,\nIT Support";
    }
}
