package com.visualpathit.account.ai;

import java.util.regex.Pattern;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.visualpathit.account.model.User;
import com.visualpathit.account.service.PostService;
import com.visualpathit.account.validator.ProfileValidator;

/**
 * The three AI features, each one prompt to the small model on Ollama:
 * improve a draft post, suggest a profile bio, and vBot's replies.
 * The answers are cleaned up and cut to the length the site allows.
 */
@Service
public class AiService {

    static final String WRITE_SYSTEM = "You edit short posts for vProfile, a social network for DevOps engineers. "
            + "Rewrite the user's draft so it is clear, friendly and correct. Keep the meaning and the facts, "
            + "write in the first person, keep it under 60 words, use at most two emoji and at most three hashtags. "
            + "Reply with the rewritten post only: no introduction, no quotes, no options.";

    static final String BIO_SYSTEM = "You write profile bios for vProfile, a social network for DevOps engineers. "
            + "Write one short first-person bio from the facts given: at most two sentences and 200 characters, "
            + "friendly, no hashtags, at most one emoji. Do not invent employers or numbers. "
            + "Reply with the bio only: no introduction, no quotes.";

    static final String VBOT_SYSTEM = "You are vBot, a helpful assistant on vProfile, a social network for DevOps "
            + "engineers. Someone mentioned you in a post or comment. Answer their question or react to their post "
            + "in at most three short sentences. Be practical, accurate and friendly. If you are not sure, say so. "
            + "No hashtags. Reply with the answer only.";

    static final int MAX_BIO = Math.min(ProfileValidator.MAX_BIO, 240);
    static final int MAX_WRITE = PostService.MAX_POST_LENGTH;
    static final int MAX_REPLY = PostService.MAX_COMMENT_LENGTH;
    static final int MAX_INPUT = 1500;

    private static final Pattern THINK = Pattern.compile("(?s)<think>.*?</think>");
    private static final Pattern PREAMBLE = Pattern.compile(
            "(?i)^(sure|okay|ok|certainly|of course|here(?:'s| is| are)|rewritten|revised|improved|bio)\\b[^\\n]*:\\s*\\n");

    @Autowired
    private OllamaClient ollama;

    public AiService() {
    }

    AiService(final OllamaClient ollama) {
        this.ollama = ollama;
    }

    /** "Help me write": a better version of the user's draft post. */
    public String improvePost(final String draft) {
        String text = draft == null ? "" : draft.strip();
        if (text.isEmpty()) {
            throw new IllegalArgumentException("Write a few words first, then let the AI polish them.");
        }
        return clean(ollama.generate(WRITE_SYSTEM, limit(text, MAX_INPUT), 160), MAX_WRITE);
    }

    /** A bio suggestion from what the profile already says. */
    public String suggestBio(final User user, final String jobTitle, final String skills, final String location) {
        StringBuilder facts = new StringBuilder();
        facts.append("Name: ").append(user.getName()).append('\n');
        appendIf(facts, "Job title", jobTitle);
        appendIf(facts, "Skills", skills);
        appendIf(facts, "Location", location);
        if (isBlank(jobTitle) && isBlank(skills)) {
            facts.append("Interests: DevOps, cloud, automation\n");
        }
        return clean(ollama.generate(BIO_SYSTEM, facts.toString(), 90), MAX_BIO);
    }

    /**
     * vBot's reply to a post, or to a comment on a post.
     *
     * @param postAuthor who wrote the post
     * @param postBody   the post's text
     * @param asker      who wrote the comment that mentioned vBot, or null when the post itself did
     * @param comment    that comment's text, or null
     */
    public String vbotReply(final String postAuthor, final String postBody, final String asker, final String comment) {
        StringBuilder prompt = new StringBuilder();
        prompt.append(postAuthor).append(" posted: ").append(limit(postBody, MAX_INPUT)).append('\n');
        if (comment != null) {
            prompt.append(asker).append(" commented: ").append(limit(comment, MAX_INPUT)).append('\n');
            prompt.append("Reply to ").append(asker).append("'s comment.");
        } else {
            prompt.append("Reply to the post.");
        }
        return clean(ollama.generate(VBOT_SYSTEM, prompt.toString(), 180), MAX_REPLY);
    }

    /** A free question from the /user/ai page, so students can try the model directly. */
    public String ask(final String question) {
        String text = question == null ? "" : question.strip();
        if (text.isEmpty()) {
            throw new IllegalArgumentException("Type a question first.");
        }
        return clean(ollama.generate("You are a helpful assistant. Answer briefly.", limit(text, MAX_INPUT), 250),
                MAX_WRITE);
    }

    /** Removes what small models like to add around the answer, and cuts it to {@code max} characters. */
    static String clean(final String raw, final int max) {
        String s = raw == null ? "" : THINK.matcher(raw).replaceAll("").strip();
        s = PREAMBLE.matcher(s).replaceFirst("").strip();
        if (s.length() >= 2 && (s.startsWith("\"") && s.endsWith("\"") || s.startsWith("“") && s.endsWith("”"))) {
            s = s.substring(1, s.length() - 1).strip();
        }
        s = s.replace("**", "").replaceAll("\\s*\\*+\\s*$", "").strip();
        if (s.isEmpty()) {
            throw new OllamaClient.AiUnavailableException("The AI returned an empty answer. Try again.");
        }
        if (s.length() > max) {
            int cut = s.lastIndexOf(' ', max - 1);
            s = s.substring(0, cut > max / 2 ? cut : max - 1).strip() + "…";
        }
        return s;
    }

    private static String limit(final String s, final int max) {
        return s.length() <= max ? s : s.substring(0, max);
    }

    private static void appendIf(final StringBuilder sb, final String label, final String value) {
        if (!isBlank(value)) {
            sb.append(label).append(": ").append(limit(value.strip(), 200)).append('\n');
        }
    }

    private static boolean isBlank(final String s) {
        return s == null || s.isBlank();
    }
}
