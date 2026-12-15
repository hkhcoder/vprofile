package com.visualpathit.account.messagingTest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.Test;
import org.springframework.amqp.AmqpConnectException;
import org.springframework.amqp.core.AmqpTemplate;

import com.visualpathit.account.messaging.EventPublisher;
import com.visualpathit.account.messaging.NotificationListener;
import com.visualpathit.account.messaging.SocialEvent;
import com.visualpathit.account.model.NotificationType;
import com.visualpathit.account.service.NotificationService;

class SocialEventTest {

    @Test
    void messageRoundTrip() {
        SocialEvent e = new SocialEvent(NotificationType.LIKE, 7, 12, 105L);
        assertEquals("LIKE|7|12|105", e.toMessage());
        assertEquals("social.like", e.routingKey());
        SocialEvent back = SocialEvent.parse(e.toMessage());
        assertEquals(NotificationType.LIKE, back.getType());
        assertEquals(7, back.getActorId());
        assertEquals(12, back.getRecipientId());
        assertEquals(105L, back.getPostId());
    }

    @Test
    void followHasNoPost() {
        SocialEvent e = SocialEvent.parse(new SocialEvent(NotificationType.FOLLOW, 3, 4, null).toMessage());
        assertNull(e.getPostId());
    }

    @Test
    void badMessagesAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> SocialEvent.parse("hello"));
    }

    @Test
    void publisherSendsToTheExchange() {
        AmqpTemplate amqp = mock(AmqpTemplate.class);
        NotificationService notifications = mock(NotificationService.class);
        new EventPublisher(amqp, notifications).publish(new SocialEvent(NotificationType.COMMENT, 1, 2, 3L));
        verify(amqp).convertAndSend(EventPublisher.EXCHANGE, "social.comment", "COMMENT|1|2|3");
        verify(notifications, never()).create(any());
    }

    @Test
    void noNotificationForYourself() {
        AmqpTemplate amqp = mock(AmqpTemplate.class);
        new EventPublisher(amqp, mock(NotificationService.class)).publish(new SocialEvent(NotificationType.LIKE, 5, 5, 1L));
        verify(amqp, never()).convertAndSend(anyString(), anyString(), any(Object.class));
    }

    @Test
    void whenRabbitMqIsDownTheNotificationIsWrittenDirectly() {
        AmqpTemplate amqp = mock(AmqpTemplate.class);
        NotificationService notifications = mock(NotificationService.class);
        doThrow(new AmqpConnectException(new java.net.ConnectException("refused")))
                .when(amqp).convertAndSend(anyString(), anyString(), any(Object.class));
        EventPublisher publisher = new EventPublisher(amqp, notifications);
        publisher.publish(new SocialEvent(NotificationType.FOLLOW, 1, 2, null));
        verify(notifications).create(any(SocialEvent.class));
        assertEquals(1, publisher.getFallbacks());
    }

    @Test
    void afterAFailureRabbitMqIsSkippedForAWhile() {
        AmqpTemplate amqp = mock(AmqpTemplate.class);
        NotificationService notifications = mock(NotificationService.class);
        doThrow(new AmqpConnectException(new java.net.ConnectException("refused")))
                .when(amqp).convertAndSend(anyString(), anyString(), any(Object.class));
        EventPublisher publisher = new EventPublisher(amqp, notifications);
        publisher.publish(new SocialEvent(NotificationType.FOLLOW, 1, 2, null));
        publisher.publish(new SocialEvent(NotificationType.LIKE, 1, 2, 9L));
        publisher.publish(new SocialEvent(NotificationType.COMMENT, 1, 2, 9L));
        // one slow attempt, then straight to MySQL without waiting on the broker
        verify(amqp, times(1)).convertAndSend(anyString(), anyString(), any(Object.class));
        verify(notifications, times(3)).create(any(SocialEvent.class));
        assertEquals(3, publisher.getFallbacks());
    }

    @Test
    void listenerIgnoresGarbage() {
        NotificationService notifications = mock(NotificationService.class);
        NotificationListener listener = new NotificationListener(notifications);
        listener.onEvent("not an event");
        listener.onEvent("LIKE|1|2|3");
        verify(notifications, times(1)).create(any(SocialEvent.class));
        assertEquals(1, listener.getConsumed());
    }
}
