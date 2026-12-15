package com.visualpathit.account.messaging;

import java.util.concurrent.atomic.AtomicLong;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.core.AmqpTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.visualpathit.account.service.NotificationService;

/**
 * Sends social events to the RabbitMQ topic exchange {@value #EXCHANGE}.
 * Events are sent only after the database transaction commits, so the listener never sees
 * a post or follow that was rolled back. If RabbitMQ is down the notification is written
 * straight to MySQL instead, so users still get it, and RabbitMQ is skipped for the
 * next 30 s.
 */
@Component
public class EventPublisher {

    public static final String EXCHANGE = "vprofile.events";
    public static final String QUEUE = "vprofile.notifications";

    static final long RETRY_AFTER_MS = 30_000;

    private static final Logger LOG = LoggerFactory.getLogger(EventPublisher.class);

    private final AmqpTemplate amqpTemplate;
    private final NotificationService notificationService;
    private final AtomicLong published = new AtomicLong();
    private final AtomicLong fallbacks = new AtomicLong();
    /** After a failure RabbitMQ is skipped until this time, so clicks don't wait on a dead broker. */
    private volatile long skipUntil;

    @Autowired
    public EventPublisher(final AmqpTemplate amqpTemplate, final NotificationService notificationService) {
        this.amqpTemplate = amqpTemplate;
        this.notificationService = notificationService;
    }

    public void publish(final SocialEvent event) {
        if (event.getActorId() == event.getRecipientId()) {
            return; // no notifications for liking your own post
        }
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    send(event);
                }
            });
        } else {
            send(event);
        }
    }

    private void send(final SocialEvent event) {
        if (System.currentTimeMillis() < skipUntil) {
            fallback(event);
            return;
        }
        try {
            amqpTemplate.convertAndSend(EXCHANGE, event.routingKey(), event.toMessage());
            published.incrementAndGet();
            LOG.debug("Published {} to {}", event, EXCHANGE);
        } catch (AmqpException e) {
            skipUntil = System.currentTimeMillis() + RETRY_AFTER_MS;
            LOG.warn("RabbitMQ unavailable ({}); writing notifications directly to MySQL for the next {} s",
                    e.getMessage(), RETRY_AFTER_MS / 1000);
            fallback(event);
        }
    }

    private void fallback(final SocialEvent event) {
        fallbacks.incrementAndGet();
        notificationService.create(event);
    }

    public long getPublished() {
        return published.get();
    }

    public long getFallbacks() {
        return fallbacks.get();
    }
}
