package com.visualpathit.account.ai;

import java.io.IOException;
import java.net.ConnectException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpConnectTimeoutException;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.channels.UnresolvedAddressException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

/**
 * Talks to the Ollama server (the ai01 VM) over its REST API.
 * <ul>
 *   <li>POST /api/generate: send a prompt, get the model's answer</li>
 *   <li>GET /api/version, /api/tags, /api/ps: is it up, which models are installed and loaded</li>
 * </ul>
 * If Ollama cannot be reached, calls fail fast for the next {@value #RETRY_AFTER_MS} ms,
 * so pages never wait on a server that is down (the same idea as Memcached and RabbitMQ).
 */
@Component
public class OllamaClient {

    static final long RETRY_AFTER_MS = 30_000;
    private static final Logger LOG = LoggerFactory.getLogger(OllamaClient.class);
    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(3);
    private static final Duration STATUS_TIMEOUT = Duration.ofSeconds(5);
    private static final int HTTP_OK = 200;

    private final String baseUrl;
    private final String model;
    private final Duration timeout;
    private final int threads;
    private final HttpClient http;

    private final AtomicLong requests = new AtomicLong();
    private final AtomicLong failures = new AtomicLong();
    private final AtomicLong totalMillis = new AtomicLong();
    private volatile long lastMillis;
    private volatile double lastTokensPerSecond;
    private volatile long skipUntil;

    public OllamaClient(@Value("${ollama.url:http://ai01:11434}") final String baseUrl,
                        @Value("${ollama.model:gemma3:1b}") final String model,
                        @Value("${ollama.timeout.seconds:90}") final int timeoutSeconds,
                        @Value("${ollama.threads:0}") final int threads) {
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.model = model;
        this.timeout = Duration.ofSeconds(timeoutSeconds);
        this.threads = threads;
        this.http = HttpClient.newBuilder().connectTimeout(CONNECT_TIMEOUT).build();
    }

    /** Thrown when Ollama is down, too slow or returns an error. The message is safe to show to users. */
    public static class AiUnavailableException extends RuntimeException {
        private static final long serialVersionUID = 1L;

        public AiUnavailableException(final String message) {
            super(message);
        }
    }

    /**
     * Asks the model one question and returns its raw answer.
     *
     * @param system    instructions for the model (its "role")
     * @param prompt    the user's text
     * @param maxTokens upper limit for the length of the answer
     */
    public String generate(final String system, final String prompt, final int maxTokens) {
        if (System.currentTimeMillis() < skipUntil) {
            failures.incrementAndGet();
            throw new AiUnavailableException("The AI server is offline right now. Try again in a minute.");
        }
        ObjectNode body = JSON.createObjectNode();
        body.put("model", model);
        body.put("system", system);
        body.put("prompt", prompt);
        body.put("stream", false);
        body.put("keep_alive", "30m"); // keep the model in memory between requests
        ObjectNode options = body.putObject("options");
        options.put("num_predict", maxTokens);
        options.put("temperature", 0.7);
        if (threads > 0) {
            // CPU threads for the model. Ollama guesses from the CPUs it can see, which is wrong
            // in some VMs and containers; one thread per CPU of ai01 is the right number.
            options.put("num_thread", threads);
        }

        long start = System.currentTimeMillis();
        requests.incrementAndGet();
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + "/api/generate"))
                    .timeout(timeout)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(body)))
                    .build();
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            JsonNode json = JSON.readTree(response.body());
            if (response.statusCode() != HTTP_OK) {
                String error = json.path("error").asString("HTTP " + response.statusCode());
                LOG.warn("Ollama returned {}: {}", response.statusCode(), error);
                throw new AiUnavailableException("The AI server answered with an error: " + error);
            }
            long ms = System.currentTimeMillis() - start;
            totalMillis.addAndGet(ms);
            lastMillis = ms;
            long evalCount = json.path("eval_count").asLong(0);
            long evalNanos = json.path("eval_duration").asLong(0);
            if (evalCount > 0 && evalNanos > 0) {
                lastTokensPerSecond = evalCount * 1e9 / evalNanos;
            }
            LOG.debug("Ollama answered in {} ms ({} tokens)", ms, evalCount);
            return json.path("response").asString("");
        } catch (AiUnavailableException e) {
            failures.incrementAndGet();
            throw e;
        } catch (HttpConnectTimeoutException | ConnectException | UnresolvedAddressException e) {
            failures.incrementAndGet();
            skipUntil = System.currentTimeMillis() + RETRY_AFTER_MS;
            LOG.warn("Ollama at {} is not reachable ({}); AI features are off for {} s",
                    baseUrl, e.toString(), RETRY_AFTER_MS / 1000);
            throw new AiUnavailableException("The AI server is offline right now. Try again in a minute.");
        } catch (HttpTimeoutException e) {
            failures.incrementAndGet();
            LOG.warn("Ollama did not answer within {} s", timeout.toSeconds());
            throw new AiUnavailableException("The AI server is busy and took too long. Try again.");
        } catch (IOException | RuntimeException e) {
            failures.incrementAndGet();
            if (e instanceof IOException && e.getCause() instanceof ConnectException) {
                skipUntil = System.currentTimeMillis() + RETRY_AFTER_MS;
            }
            LOG.warn("Ollama call failed: {}", e.toString());
            throw new AiUnavailableException("The AI server is offline right now. Try again in a minute.");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            failures.incrementAndGet();
            throw new AiUnavailableException("The request was interrupted.");
        }
    }

    /** What the /user/ai page shows about the server. Never throws. */
    public Status status() {
        Status s = new Status();
        s.url = baseUrl;
        s.model = model;
        try {
            s.version = getJson("/api/version").path("version").asString("unknown");
            s.reachable = true;
            for (JsonNode m : getJson("/api/tags").path("models")) {
                String name = m.path("name").asString("");
                s.installed.add(name);
                if (sameModel(name, model)) {
                    s.modelInstalled = true;
                    s.modelSizeMb = m.path("size").asLong(0) / (1024 * 1024);
                }
            }
            for (JsonNode m : getJson("/api/ps").path("models")) {
                if (sameModel(m.path("name").asString(""), model)) {
                    s.modelLoaded = true;
                }
            }
            skipUntil = 0; // it is up again
        } catch (IOException | RuntimeException e) {
            s.problem = e instanceof ConnectException || e.getCause() instanceof ConnectException
                    ? "Connection refused" : e.toString();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            s.problem = "interrupted";
        }
        return s;
    }

    /** "gemma3:1b" and "gemma3:1b" match; "llama3.2" also matches "llama3.2:latest". */
    static boolean sameModel(final String installed, final String wanted) {
        String a = installed.contains(":") ? installed : installed + ":latest";
        String b = wanted.contains(":") ? wanted : wanted + ":latest";
        return a.equals(b);
    }

    private JsonNode getJson(final String path) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + path)).timeout(STATUS_TIMEOUT).GET().build();
        HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != HTTP_OK) {
            throw new IOException(path + " returned HTTP " + response.statusCode());
        }
        return JSON.readTree(response.body());
    }

    public String getModel() {
        return model;
    }

    public String getBaseUrl() {
        return baseUrl;
    }

    /** CPU threads requested per answer; 0 means Ollama decides. */
    public int getThreads() {
        return threads;
    }

    public long getRequests() {
        return requests.get();
    }

    public long getFailures() {
        return failures.get();
    }

    /** Average time of the successful calls, in milliseconds. */
    public long getAverageMillis() {
        long ok = requests.get() - failures.get();
        return ok <= 0 ? 0 : totalMillis.get() / ok;
    }

    public long getLastMillis() {
        return lastMillis;
    }

    public double getLastTokensPerSecond() {
        return lastTokensPerSecond;
    }

    /** Server details for the status page. */
    public static class Status {
        private String url;
        private String model;
        private boolean reachable;
        private String version;
        private boolean modelInstalled;
        private boolean modelLoaded;
        private long modelSizeMb;
        private final List<String> installed = new ArrayList<>();
        private String problem;

        public String getUrl() {
            return url;
        }

        public String getModel() {
            return model;
        }

        public boolean isReachable() {
            return reachable;
        }

        public String getVersion() {
            return version;
        }

        public boolean isModelInstalled() {
            return modelInstalled;
        }

        public boolean isModelLoaded() {
            return modelLoaded;
        }

        public long getModelSizeMb() {
            return modelSizeMb;
        }

        public List<String> getInstalled() {
            return installed;
        }

        public String getProblem() {
            return problem;
        }
    }
}
