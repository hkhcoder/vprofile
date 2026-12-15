package com.visualpathit.account.service;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.visualpathit.account.messaging.EventPublisher;
import com.visualpathit.account.messaging.SocialEvent;
import com.visualpathit.account.messaging.VbotPublisher;
import com.visualpathit.account.model.Comment;
import com.visualpathit.account.model.NotificationType;
import com.visualpathit.account.model.Post;
import com.visualpathit.account.model.User;
import com.visualpathit.account.repository.CommentRepository;
import com.visualpathit.account.repository.PostLikeRepository;
import com.visualpathit.account.repository.PostRepository;
import com.visualpathit.account.view.CommentView;
import com.visualpathit.account.view.PostView;

@Service
public class PostService {

    public static final int PAGE_SIZE = 10;
    public static final int MAX_POST_LENGTH = 1000;
    public static final int MAX_COMMENT_LENGTH = 500;
    /** Comments shown under a post in the feed; the post page shows all of them. */
    public static final int FEED_COMMENTS = 2;

    /** A wrong input from the user; the message is shown on the page. */
    public static class PostException extends RuntimeException {
        private static final long serialVersionUID = 1L;

        public PostException(final String message) {
            super(message);
        }
    }

    /** Result of a like/unlike click. */
    public record LikeResult(boolean liked, int count) {
    }

    @Autowired
    private PostRepository postRepository;

    @Autowired
    private PostLikeRepository likeRepository;

    @Autowired
    private CommentRepository commentRepository;

    @Autowired
    private ImageService imageService;

    @Autowired
    private ProfileService profileService;

    @Autowired
    private EventPublisher eventPublisher;

    @Autowired
    private VbotPublisher vbotPublisher;

    @Transactional
    public Post create(final User author, final String text, final MultipartFile image) {
        String body = text == null ? "" : text.strip();
        boolean hasImage = image != null && !image.isEmpty();
        if (body.isEmpty() && !hasImage) {
            throw new PostException("Write something or add a picture.");
        }
        if (body.length() > MAX_POST_LENGTH) {
            throw new PostException("Posts can be up to " + MAX_POST_LENGTH + " characters.");
        }
        Post post = new Post();
        post.setAuthor(author);
        post.setBody(body);
        post.setImageId(imageService.store(image, author.getId(), ImageService.Kind.POST));
        postRepository.save(post);
        profileService.evict(author.getId());
        if (VbotPublisher.mentionsVbot(body) && !isVbot(author)) {
            vbotPublisher.request(post.getId(), 0);
        }
        return post;
    }

    /** Deletes the post if it belongs to the user. Likes, comments and notifications go with it. */
    @Transactional
    public boolean delete(final User me, final long postId) {
        Post post = postRepository.findById(postId).orElse(null);
        if (post == null || !post.getAuthor().getId().equals(me.getId())) {
            return false;
        }
        Long imageId = post.getImageId();
        postRepository.delete(post);
        if (imageId != null) {
            imageService.delete(imageId);
        }
        profileService.evict(me.getId());
        return true;
    }

    @Transactional
    public LikeResult toggleLike(final User me, final long postId) {
        Post post = postRepository.findById(postId).orElseThrow(() -> new PostException("That post no longer exists."));
        boolean liked;
        if (likeRepository.unlike(me.getId(), postId) > 0) {
            postRepository.addLikes(postId, -1);
            liked = false;
        } else {
            liked = true;
            if (likeRepository.like(me.getId(), postId) > 0) {
                postRepository.addLikes(postId, 1);
                eventPublisher.publish(new SocialEvent(NotificationType.LIKE, me.getId(), post.getAuthor().getId(),
                        postId));
            }
        }
        int count = postRepository.findById(postId).map(Post::getLikeCount).orElse(0);
        return new LikeResult(liked, count);
    }

    @Transactional
    public void comment(final User me, final long postId, final String text) {
        String body = text == null ? "" : text.strip();
        if (body.isEmpty()) {
            throw new PostException("Write a comment first.");
        }
        if (body.length() > MAX_COMMENT_LENGTH) {
            throw new PostException("Comments can be up to " + MAX_COMMENT_LENGTH + " characters.");
        }
        Post post = postRepository.findById(postId).orElseThrow(() -> new PostException("That post no longer exists."));
        Comment c = new Comment();
        c.setPost(post);
        c.setAuthor(me);
        c.setBody(body);
        commentRepository.save(c);
        postRepository.addComments(postId, 1);
        eventPublisher.publish(new SocialEvent(NotificationType.COMMENT, me.getId(), post.getAuthor().getId(), postId));
        if (VbotPublisher.mentionsVbot(body) && !isVbot(me)) {
            vbotPublisher.request(postId, c.getId() == null ? 0 : c.getId());
        }
    }

    private static boolean isVbot(final User user) {
        return VbotPublisher.USERNAME.equals(user.getUsername());
    }

    /**
     * Home feed page. When the user follows nobody yet (a brand-new account) everyone's
     * latest posts are shown instead, so the feed is never empty.
     */
    @Transactional(readOnly = true)
    public List<PostView> feed(final User me, final Long before, final boolean everyone) {
        long cursor = before == null ? Long.MAX_VALUE : before;
        List<Post> posts = everyone
                ? postRepository.latest(cursor, Limit.of(PAGE_SIZE))
                : postRepository.feed(me.getId(), cursor, Limit.of(PAGE_SIZE));
        return toViews(posts, me, FEED_COMMENTS);
    }

    @Transactional(readOnly = true)
    public List<PostView> byAuthor(final User viewer, final long authorId, final Long before) {
        long cursor = before == null ? Long.MAX_VALUE : before;
        return toViews(postRepository.byAuthor(authorId, cursor, Limit.of(PAGE_SIZE)), viewer, FEED_COMMENTS);
    }

    /** One post with all its comments, or null. */
    @Transactional(readOnly = true)
    public PostView single(final User viewer, final long postId) {
        Post post = postRepository.findWithAuthor(postId);
        if (post == null) {
            return null;
        }
        return toViews(List.of(post), viewer, Integer.MAX_VALUE).get(0);
    }

    @Transactional(readOnly = true)
    public List<Long> photoIds(final long userId, final int max) {
        return postRepository.photoIds(userId, Limit.of(max));
    }

    private List<PostView> toViews(final List<Post> posts, final User viewer, final int commentsPerPost) {
        if (posts.isEmpty()) {
            return List.of();
        }
        List<Long> ids = posts.stream().map(Post::getId).toList();
        Set<Long> liked = new HashSet<>(likeRepository.likedAmong(viewer.getId(), ids));
        Map<Long, PostView> views = new HashMap<>();
        List<PostView> result = posts.stream().map(p -> {
            PostView v = new PostView(p, liked.contains(p.getId()), viewer.getId());
            views.put(p.getId(), v);
            return v;
        }).toList();
        // comments come oldest-first; keep the newest N per post, still oldest-first
        Map<Long, List<Comment>> byPost = new HashMap<>();
        for (Comment c : commentRepository.forPosts(ids)) {
            byPost.computeIfAbsent(c.getPost().getId(), k -> new java.util.ArrayList<>()).add(c);
        }
        byPost.forEach((postId, list) -> {
            int from = Math.max(0, list.size() - commentsPerPost);
            for (Comment c : list.subList(from, list.size())) {
                views.get(postId).getComments().add(new CommentView(c));
            }
        });
        return result;
    }
}
