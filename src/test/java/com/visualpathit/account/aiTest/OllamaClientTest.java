package com.visualpathit.account.aiTest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import com.visualpathit.account.ai.OllamaClient;

/** Runs the client against a tiny fake Ollama server on a free local port. */
class OllamaClientTest {

    private HttpServer server;
    private OllamaClient client;
    private final AtomicReference<String> lastBody = new AtomicReference<>();
    private final AtomicInteger generateCalls = new AtomicInteger();
    private volatile int generateStatus = 200;
    private volatile String generateReply =
            "{\"response\":\"Hello from the model\",\"eval_count\":20,\"eval_duration\":2000000000}";

    @BeforeEach
    void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/api/generate", ex -> {
            generateCalls.incrementAndGet();
            lastBody.set(new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            reply(ex, generateStatus, generateReply);
        });
        server.createContext("/api/version", ex -> reply(ex, 200, "{\"version\":\"0.13.0\"}"));
        server.createContext("/api/tags", ex -> reply(ex, 200,
                "{\"models\":[{\"name\":\"gemma3:1b\",\"size\":815000000},{\"name\":\"llama3.2:latest\",\"size\":2000000000}]}"));
        server.createContext("/api/ps", ex -> reply(ex, 200, "{\"models\":[{\"name\":\"gemma3:1b\"}]}"));
        server.start();
        client = new OllamaClient("http://127.0.0.1:" + server.getAddress().getPort(), "gemma3:1b", 5, 2);
    }

    @AfterEach
    void stop() {
        server.stop(0);
    }

    private static void reply(final HttpExchange ex, final int status, final String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().add("Content-Type", "application/json");
        ex.sendResponseHeaders(status, bytes.length);
        try (OutputStream out = ex.getResponseBody()) {
            out.write(bytes);
        }
    }

    @Test
    void generateSendsModelSystemAndPrompt() {
        assertEquals("Hello from the model", client.generate("be brief", "Say \"hi\"", 50));
        String body = lastBody.get();
        assertTrue(body.contains("\"model\":\"gemma3:1b\""), body);
        assertTrue(body.contains("\"system\":\"be brief\""), body);
        assertTrue(body.contains("\"prompt\":\"Say \\\"hi\\\"\""), body);
        assertTrue(body.contains("\"stream\":false"), body);
        assertTrue(body.contains("\"num_predict\":50"), body);
        assertTrue(body.contains("\"num_thread\":2"), body);
        assertEquals(1, client.getRequests());
        assertEquals(0, client.getFailures());
        assertEquals(10.0, client.getLastTokensPerSecond(), 0.01);
    }

    @Test
    void anErrorFromOllamaBecomesAFriendlyException() {
        generateStatus = 404;
        generateReply = "{\"error\":\"model 'gemma3:1b' not found\"}";
        OllamaClient.AiUnavailableException e =
                assertThrows(OllamaClient.AiUnavailableException.class, () -> client.generate("s", "p", 10));
        assertTrue(e.getMessage().contains("not found"), e.getMessage());
        assertEquals(1, client.getFailures());
    }

    @Test
    void aDownServerIsSkippedForAWhile() throws IOException {
        int freePort;
        try (ServerSocket s = new ServerSocket(0)) {
            freePort = s.getLocalPort(); // nothing listens here after the socket closes
        }
        OllamaClient down = new OllamaClient("http://127.0.0.1:" + freePort, "gemma3:1b", 5, 2);
        assertThrows(OllamaClient.AiUnavailableException.class, () -> down.generate("s", "p", 10));
        long start = System.currentTimeMillis();
        assertThrows(OllamaClient.AiUnavailableException.class, () -> down.generate("s", "p", 10));
        assertTrue(System.currentTimeMillis() - start < 200, "second call should fail at once");
        assertEquals(2, down.getFailures());
    }

    @Test
    void statusReadsVersionModelsAndLoadedModel() {
        OllamaClient.Status s = client.status();
        assertTrue(s.isReachable());
        assertEquals("0.13.0", s.getVersion());
        assertTrue(s.isModelInstalled());
        assertTrue(s.isModelLoaded());
        assertEquals(777, s.getModelSizeMb());
        assertEquals(2, s.getInstalled().size());
    }

    @Test
    void statusOfADownServerHasAProblem() throws IOException {
        int freePort;
        try (ServerSocket sock = new ServerSocket(0)) {
            freePort = sock.getLocalPort();
        }
        OllamaClient.Status s = new OllamaClient("http://127.0.0.1:" + freePort, "gemma3:1b", 5, 2).status();
        assertFalse(s.isReachable());
        assertTrue(s.getProblem() != null && !s.getProblem().isEmpty());
    }

    @Test
    void aModelWithoutTagMatchesLatest() {
        OllamaClient llama = new OllamaClient("http://127.0.0.1:" + server.getAddress().getPort(), "llama3.2", 5, 0);
        assertTrue(llama.status().isModelInstalled());
        OllamaClient other = new OllamaClient("http://127.0.0.1:" + server.getAddress().getPort(), "qwen3:0.6b", 5, 0);
        assertFalse(other.status().isModelInstalled());
    }

    @Test
    void trailingSlashInTheUrlIsIgnored() {
        assertEquals("http://ai01:11434", new OllamaClient("http://ai01:11434/", "m", 5, 0).getBaseUrl());
    }
}
