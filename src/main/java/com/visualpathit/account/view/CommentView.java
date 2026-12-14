package com.visualpathit.account.view;

import com.visualpathit.account.model.Comment;

public class CommentView {

    private final Long id;
    private final UserSummary author;
    private final String body;
    private final String timeAgo;

    public CommentView(final Comment c) {
        this.id = c.getId();
        this.author = UserSummary.of(c.getAuthor());
        this.body = c.getBody();
        this.timeAgo = TimeAgo.of(c.getCreatedAt());
    }

    public Long getId() {
        return id;
    }

    public UserSummary getAuthor() {
        return author;
    }

    public String getBody() {
        return body;
    }

    public String getTimeAgo() {
        return timeAgo;
    }
}
