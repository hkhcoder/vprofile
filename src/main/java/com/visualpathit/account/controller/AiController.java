package com.visualpathit.account.controller;

import java.util.Properties;

import org.springframework.amqp.core.AmqpAdmin;
import org.springframework.amqp.rabbit.core.RabbitAdmin;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.visualpathit.account.ai.AiService;
import com.visualpathit.account.ai.OllamaClient;
import com.visualpathit.account.messaging.VbotListener;
import com.visualpathit.account.messaging.VbotPublisher;
import com.visualpathit.account.service.CurrentUser;

import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

/**
 * The AI features: the "Improve with AI" and "Suggest a bio" buttons (JSON, called by app.js)
 * and the course demo page /user/ai, which shows the Ollama server and lets you try the model.
 */
@Controller
public class AiController {

    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final int UNAVAILABLE = 503;
    private static final int BAD_REQUEST = 400;

    @Autowired
    private AiService aiService;

    @Autowired
    private OllamaClient ollama;

    @Autowired
    private CurrentUser currentUser;

    @Autowired
    private VbotPublisher vbotPublisher;

    @Autowired
    private VbotListener vbotListener;

    @Autowired
    private AmqpAdmin amqpAdmin;

    @PostMapping("/ai/write")
    public ResponseEntity<String> improve(@RequestParam(value = "text", required = false) final String text) {
        currentUser.require();
        return answer(() -> aiService.improvePost(text));
    }

    @PostMapping("/ai/bio")
    public ResponseEntity<String> bio(@RequestParam(value = "jobTitle", required = false) final String jobTitle,
                                      @RequestParam(value = "skills", required = false) final String skills,
                                      @RequestParam(value = "location", required = false) final String location) {
        return answer(() -> aiService.suggestBio(currentUser.require(), jobTitle, skills, location));
    }

    @GetMapping("/user/ai")
    public String status(final Model model) {
        currentUser.require();
        addStatus(model);
        return "ai";
    }

    @PostMapping("/user/ai")
    public String ask(@RequestParam(value = "question", required = false) final String question, final Model model) {
        currentUser.require();
        model.addAttribute("question", question);
        long start = System.currentTimeMillis();
        try {
            model.addAttribute("answer", aiService.ask(question));
            model.addAttribute("answerMillis", System.currentTimeMillis() - start);
        } catch (OllamaClient.AiUnavailableException | IllegalArgumentException e) {
            model.addAttribute("askError", e.getMessage());
        }
        addStatus(model);
        return "ai";
    }

    private void addStatus(final Model model) {
        model.addAttribute("ai", ollama.status());
        model.addAttribute("client", ollama);
        model.addAttribute("vbotRequested", vbotPublisher.getRequested());
        model.addAttribute("vbotSkipped", vbotPublisher.getSkipped());
        model.addAttribute("vbotReplied", vbotListener.getReplied());
        model.addAttribute("vbotOffline", vbotListener.getOffline());
        model.addAttribute("vbotQueue", VbotPublisher.QUEUE);
        try {
            Properties q = amqpAdmin.getQueueProperties(VbotPublisher.QUEUE);
            if (q != null) {
                model.addAttribute("vbotWaiting", q.get(RabbitAdmin.QUEUE_MESSAGE_COUNT));
            }
        } catch (RuntimeException e) {
            model.addAttribute("vbotWaiting", "?");
        }
    }

    private ResponseEntity<String> answer(final java.util.function.Supplier<String> call) {
        ObjectNode json = JSON.createObjectNode();
        int status = 200;
        try {
            json.put("text", call.get());
        } catch (OllamaClient.AiUnavailableException e) {
            status = UNAVAILABLE;
            json.put("error", e.getMessage());
        } catch (IllegalArgumentException e) {
            status = BAD_REQUEST;
            json.put("error", e.getMessage());
        }
        return ResponseEntity.status(status).header("Content-Type", "application/json;charset=UTF-8")
                .body(JSON.writeValueAsString(json));
    }
}
