package com.deskpilot.ai;

import static org.assertj.core.api.Assertions.assertThat;

import com.deskpilot.domain.Category;
import com.deskpilot.domain.Priority;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class MockTriageServiceTest {

    private final MockTriageService triage = new MockTriageService();

    @ParameterizedTest
    @CsvSource({
            "Forgot my password, I am locked out of my account, ACCOUNT_ACCESS",
            "VPN keeps disconnecting, The internet connection drops at home, NETWORK",
            "Printer not working, The office printer shows a paper jam, HARDWARE",
            "Excel crashes, Excel shows an error when I open a file, SOFTWARE",
            "Parking pass, I need a new parking pass for the car park, OTHER"
    })
    void picksTheCategoryFromKeywords(String title, String description, Category expected) {
        assertThat(triage.triage(title, description, "Farah").category()).isEqualTo(expected);
    }

    @Test
    void wholeWordsOnlySoPasswordIsNotSoftware() {
        // "password" contains "word" (a software keyword) but must count as account access only.
        assertThat(triage.triage("Reset password", "Please reset my password", "Farah").category())
                .isEqualTo(Category.ACCOUNT_ACCESS);
        // "download" must not count as the urgency word "down".
        assertThat(triage.triage("Slow download", "My download of the file is slow", "Farah").priority())
                .isEqualTo(Priority.MEDIUM);
    }

    @Test
    void securityWordsAreUrgent() {
        assertThat(triage.triage("Phishing email", "I got a phishing email", "Ravi").priority())
                .isEqualTo(Priority.URGENT);
    }

    @Test
    void outageWordsAreHighAndQuestionsAreLow() {
        assertThat(triage.triage("Email down", "Outlook is down for all users", "Ravi").priority())
                .isEqualTo(Priority.HIGH);
        assertThat(triage.triage("Question", "How do I add a signature in Outlook?", "Ravi").priority())
                .isEqualTo(Priority.LOW);
    }

    @Test
    void draftReplyGreetsTheRequesterByFirstName() {
        TriageResult result = triage.triage("Laptop broken", "My laptop screen is broken", "Ravi");
        assertThat(result.suggestedReply()).startsWith("Hi Ravi,");
        assertThat(result.provider()).isEqualTo("mock");
    }
}
