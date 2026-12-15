package com.visualpathit.account.messaging;

import com.visualpathit.account.model.NotificationType;

/**
 * Something one user did to another (like, comment, follow). Sent through RabbitMQ as a
 * short text message such as {@code LIKE|7|12|105} (type|actorId|recipientId|postId), so
 * it is easy to read in the RabbitMQ management UI.
 */
public final class SocialEvent {

    private final NotificationType type;
    private final long actorId;
    private final long recipientId;
    private final Long postId;

    public SocialEvent(final NotificationType type, final long actorId, final long recipientId, final Long postId) {
        this.type = type;
        this.actorId = actorId;
        this.recipientId = recipientId;
        this.postId = postId;
    }

    public String toMessage() {
        return type.name() + "|" + actorId + "|" + recipientId + "|" + (postId == null ? "" : postId);
    }

    public static SocialEvent parse(final String message) {
        String[] p = message.trim().split("\\|", -1);
        if (p.length != 4) {
            throw new IllegalArgumentException("Bad event message: " + message);
        }
        return new SocialEvent(NotificationType.valueOf(p[0]), Long.parseLong(p[1]), Long.parseLong(p[2]),
                p[3].isEmpty() ? null : Long.valueOf(p[3]));
    }

    /** RabbitMQ routing key, e.g. social.like */
    public String routingKey() {
        return "social." + type.name().toLowerCase();
    }

    public NotificationType getType() {
        return type;
    }

    public long getActorId() {
        return actorId;
    }

    public long getRecipientId() {
        return recipientId;
    }

    public Long getPostId() {
        return postId;
    }

    @Override
    public String toString() {
        return toMessage();
    }
}
