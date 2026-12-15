package com.visualpathit.account.messaging;

import java.util.concurrent.atomic.AtomicLong;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.core.AmqpTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * When a post or comment mentions @vbot, a request goes to RabbitMQ (routing key
 * {@value #ROUTING_KEY}, queue {@value #QUEUE}). {@link VbotListener} answers it later, so the
 * person who posted never waits for the AI model. The message is {@code postId|commentId}
 * (commentId 0 when the post itself mentioned vBot).
 */
@Component
public class VbotPublisher {

    public static final String USERNAME = "vbot";
    public static final String QUEUE = "vprofile.vbot";
    public static final String ROUTING_KEY = "ai.vbot";

    private static final Logger LOG = LoggerFactory.getLogger(VbotPublisher.class);
    private static final Pattern MENTION = Pattern.compile("(?i)(?<![\\w@])@vbot\\b");

    private final AmqpTemplate amqpTemplate;
    private final AtomicLong requested = new AtomicLong();
    private final AtomicLong skipped = new AtomicLong();

    @Autowired
    public VbotPublisher(final AmqpTemplate amqpTemplate) {
        this.amqpTemplate = amqpTemplate;
    }

    public static boolean mentionsVbot(final String text) {
        return text != null && MENTION.matcher(text).find();
    }

    /** Sends the request after the post or comment is committed, so vBot can always read it. */
    public void request(final long postId, final long commentId) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    send(postId, commentId);
                }
            });
        } else {
            send(postId, commentId);
        }
    }

    private void send(final long postId, final long commentId) {
        try {
            amqpTemplate.convertAndSend(EventPublisher.EXCHANGE, ROUTING_KEY, postId + "|" + commentId);
            requested.incrementAndGet();
        } catch (AmqpException e) {
            // Without RabbitMQ there is no queue to wait in; vBot simply does not answer this one.
            skipped.incrementAndGet();
            LOG.warn("RabbitMQ unavailable ({}); vBot will not answer post {}", e.getMessage(), postId);
        }
    }

    public long getRequested() {
        return requested.get();
    }

    public long getSkipped() {
        return skipped.get();
    }
}
