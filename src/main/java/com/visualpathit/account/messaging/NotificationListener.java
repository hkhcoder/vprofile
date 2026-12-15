package com.visualpathit.account.messaging;

import java.util.concurrent.atomic.AtomicLong;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.ExchangeTypes;
import org.springframework.amqp.rabbit.annotation.Exchange;
import org.springframework.amqp.rabbit.annotation.Queue;
import org.springframework.amqp.rabbit.annotation.QueueBinding;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.visualpathit.account.service.NotificationService;

/**
 * Consumes social events from the durable queue {@value EventPublisher#QUEUE} and turns
 * each one into a notification row. The queue and its binding to the exchange are
 * created in RabbitMQ automatically when the app connects.
 */
@Component
public class NotificationListener {

    private static final Logger LOG = LoggerFactory.getLogger(NotificationListener.class);

    private final NotificationService notificationService;
    private final AtomicLong consumed = new AtomicLong();

    @Autowired
    public NotificationListener(final NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @RabbitListener(bindings = @QueueBinding(
            value = @Queue(name = EventPublisher.QUEUE, durable = "true"),
            exchange = @Exchange(name = EventPublisher.EXCHANGE, type = ExchangeTypes.TOPIC),
            key = "social.#"))
    public void onEvent(final String message) {
        try {
            notificationService.create(SocialEvent.parse(message));
            consumed.incrementAndGet();
        } catch (RuntimeException e) {
            // Never throw: a bad message would otherwise be redelivered forever.
            LOG.warn("Dropped event '{}': {}", message, e.toString());
        }
    }

    public long getConsumed() {
        return consumed.get();
    }
}
