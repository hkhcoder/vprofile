package com.visualpathit.account.aiTest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import com.visualpathit.account.ai.AiService;
import com.visualpathit.account.ai.OllamaClient;
import com.visualpathit.account.model.User;

class AiServiceTest {

    private OllamaClient ollama;
    private AiService ai;

    @BeforeEach
    void setUp() {
        ollama = mock(OllamaClient.class);
        ai = new AiService();
        ReflectionTestUtils.setField(ai, "ollama", ollama);
    }

    private void modelSays(final String answer) {
        when(ollama.generate(anyString(), anyString(), anyInt())).thenReturn(answer);
    }

    @Test
    void introductionsAndQuotesAreRemoved() {
        modelSays("Here's a rewritten version of your post:\n\n\"Shipped our new **CI pipeline** today! 🚀\"");
        assertEquals("Shipped our new CI pipeline today! 🚀", ai.improvePost("shipped ci pipeline today"));
    }

    @Test
    void aStrayMarkdownStarAtTheEndIsRemoved() {
        modelSays("A reverse proxy forwards requests to the backend.*");
        assertEquals("A reverse proxy forwards requests to the backend.", ai.improvePost("reverse proxy?"));
    }

    @Test
    void thinkingIsRemoved() {
        modelSays("<think>The user wants a bio.</think>\nI automate the boring parts of cloud ops.");
        User u = new User();
        u.setUsername("asha");
        assertEquals("I automate the boring parts of cloud ops.", ai.suggestBio(u, "SRE", "AWS", "Pune"));
    }

    @Test
    void longAnswersAreCutAtAWord() {
        modelSays("word ".repeat(200));
        String bio = ai.suggestBio(new User(), "SRE", null, null);
        assertTrue(bio.length() <= 240, "length " + bio.length());
        assertTrue(bio.endsWith("…"));
    }

    @Test
    void anEmptyAnswerIsAnError() {
        modelSays("   ");
        assertThrows(OllamaClient.AiUnavailableException.class, () -> ai.improvePost("hello"));
    }

    @Test
    void anEmptyDraftIsRejectedWithoutCallingTheModel() {
        assertThrows(IllegalArgumentException.class, () -> ai.improvePost("  "));
    }

    @Test
    void theBioPromptContainsTheProfileFacts() {
        modelSays("I build pipelines.");
        User u = new User();
        u.setUsername("ravi");
        ai.suggestBio(u, "DevOps Engineer", "Jenkins, Docker", "Hyderabad");
        ArgumentCaptor<String> prompt = ArgumentCaptor.forClass(String.class);
        verify(ollama).generate(anyString(), prompt.capture(), anyInt());
        assertTrue(prompt.getValue().contains("Job title: DevOps Engineer"));
        assertTrue(prompt.getValue().contains("Skills: Jenkins, Docker"));
        assertTrue(prompt.getValue().contains("Location: Hyderabad"));
    }

    @Test
    void vbotGetsThePostAndTheComment() {
        modelSays("Use kubectl rollout undo.");
        assertEquals("Use kubectl rollout undo.",
                ai.vbotReply("Priya", "Deploy went wrong", "Marcus", "@vbot how do I roll back?"));
        ArgumentCaptor<String> prompt = ArgumentCaptor.forClass(String.class);
        verify(ollama).generate(anyString(), prompt.capture(), eq(180));
        assertTrue(prompt.getValue().contains("Priya posted: Deploy went wrong"));
        assertTrue(prompt.getValue().contains("Marcus commented: @vbot how do I roll back?"));
    }
}
