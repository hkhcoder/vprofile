package com.visualpathit.account.controller;

import java.util.Properties;

import org.springframework.amqp.core.AmqpAdmin;
import org.springframework.amqp.rabbit.connection.Connection;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitAdmin;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import com.visualpathit.account.beans.Components;
import com.visualpathit.account.messaging.EventPublisher;
import com.visualpathit.account.messaging.NotificationListener;

/** Course demo page /user/rabbit: is RabbitMQ reachable, and what is flowing through it. */
@Controller
public class RabbitMqController {

    @Autowired
    private ConnectionFactory connectionFactory;

    @Autowired
    private AmqpAdmin amqpAdmin;

    @Autowired
    private Components components;

    @Autowired
    private EventPublisher eventPublisher;

    @Autowired
    private NotificationListener notificationListener;

    @GetMapping("/user/rabbit")
    public String checkRabbitMqStatus(final Model model) {
        model.addAttribute("host", components.getRabbitMqHost());
        model.addAttribute("port", components.getRabbitMqPort());
        model.addAttribute("user", components.getRabbitMqUser());
        try {
            Connection connection = connectionFactory.createConnection();
            if (!connection.isOpen()) {
                model.addAttribute("problem", "The connection to RabbitMQ is closed.");
                return "rabbitmq-error";
            }
            Object version = connection.getDelegate().getServerProperties().get("version");
            model.addAttribute("version", version == null ? "unknown" : version.toString());
            Properties q = amqpAdmin.getQueueProperties(EventPublisher.QUEUE);
            if (q != null) {
                model.addAttribute("queueMessages", q.get(RabbitAdmin.QUEUE_MESSAGE_COUNT));
                model.addAttribute("queueConsumers", q.get(RabbitAdmin.QUEUE_CONSUMER_COUNT));
            }
            model.addAttribute("exchange", EventPublisher.EXCHANGE);
            model.addAttribute("queue", EventPublisher.QUEUE);
            model.addAttribute("published", eventPublisher.getPublished());
            model.addAttribute("consumed", notificationListener.getConsumed());
            model.addAttribute("fallbacks", eventPublisher.getFallbacks());
            return "rabbitmq";
        } catch (RuntimeException e) {
            model.addAttribute("problem", e.getMessage());
            return "rabbitmq-error";
        }
    }
}
