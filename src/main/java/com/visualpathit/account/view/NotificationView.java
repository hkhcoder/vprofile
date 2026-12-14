package com.visualpathit.account.view;

import com.visualpathit.account.model.Notification;

public class NotificationView {

    private final Long id;
    private final UserSummary actor;
    private final String type;
    private final Long postId;
    private final boolean read;
    private final String timeAgo;

    public NotificationView(final Notification n) {
        this.id = n.getId();
        this.actor = UserSummary.of(n.getActor());
        this.type = n.getType().name();
        this.postId = n.getPostId();
        this.read = n.isRead();
        this.timeAgo = TimeAgo.of(n.getCreatedAt());
    }

    /** The sentence after the actor's name. */
    public String getText() {
        switch (type) {
            case "LIKE":
                return "liked your post";
            case "COMMENT":
                return "commented on your post";
            default:
                return "started following you";
        }
    }

    public Long getId() {
        return id;
    }

    public UserSummary getActor() {
        return actor;
    }

    public String getType() {
        return type;
    }

    public Long getPostId() {
        return postId;
    }

    public boolean isRead() {
        return read;
    }

    public String getTimeAgo() {
        return timeAgo;
    }
}
