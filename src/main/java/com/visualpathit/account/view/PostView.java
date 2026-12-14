package com.visualpathit.account.view;

import java.util.ArrayList;
import java.util.List;

import com.visualpathit.account.model.Post;

/** A post ready for the page: author, counters, "liked by me" and a few comments. */
public class PostView {

    private final Long id;
    private final UserSummary author;
    private final String body;
    private final Long imageId;
    private final int likeCount;
    private final int commentCount;
    private final String timeAgo;
    private final boolean likedByMe;
    private final boolean mine;
    private final List<CommentView> comments = new ArrayList<>();

    public PostView(final Post p, final boolean likedByMe, final Long viewerId) {
        this.id = p.getId();
        this.author = UserSummary.of(p.getAuthor());
        this.body = p.getBody();
        this.imageId = p.getImageId();
        this.likeCount = p.getLikeCount();
        this.commentCount = p.getCommentCount();
        this.timeAgo = TimeAgo.of(p.getCreatedAt());
        this.likedByMe = likedByMe;
        this.mine = viewerId != null && viewerId.equals(author.getId());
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

    public Long getImageId() {
        return imageId;
    }

    public int getLikeCount() {
        return likeCount;
    }

    public int getCommentCount() {
        return commentCount;
    }

    public String getTimeAgo() {
        return timeAgo;
    }

    public boolean isLikedByMe() {
        return likedByMe;
    }

    public boolean isMine() {
        return mine;
    }

    public List<CommentView> getComments() {
        return comments;
    }

    /** True when the card shows only some of the comments. */
    public boolean isMoreComments() {
        return commentCount > comments.size();
    }
}
