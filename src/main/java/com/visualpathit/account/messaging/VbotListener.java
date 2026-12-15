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

import com.visualpathit.account.ai.AiService;
import com.visualpathit.account.ai.OllamaClient;
import com.visualpathit.account.model.Comment;
import com.visualpathit.account.model.NotificationType;
import com.visualpathit.account.model.Post;
import com.visualpathit.account.model.User;
import com.visualpathit.account.repository.CommentRepository;
import com.visualpathit.account.repository.PostRepository;
import com.visualpathit.account.repository.UserRepository;
import com.visualpathit.account.service.PostService;

/**
 * vBot's worker: takes requests from the queue {@value VbotPublisher#QUEUE} one at a time
 * (a small model on a CPU answers one question at a time), asks the AI model, and posts the
 * answer as a comment from the vbot user. That comment notifies the post's author through the
 * normal notification pipeline. Never throws, so a bad message is not redelivered forever.
 */
@Component
public class VbotListener {

    static final String OFFLINE_REPLY = "🤖 Sorry, I can't think right now: my AI server (ai01) is not answering. "
            + "Please ask me again later!";

    private static final Logger LOG = LoggerFactory.getLogger(VbotListener.class);

    @Autowired
    private AiService aiService;

    @Autowired
    private PostService postService;

    @Autowired
    private PostRepository postRepository;

    @Autowired
    private CommentRepository commentRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EventPublisher eventPublisher;

    private final AtomicLong replied = new AtomicLong();
    private final AtomicLong offline = new AtomicLong();

    @RabbitListener(bindings = @QueueBinding(
            value = @Queue(name = VbotPublisher.QUEUE, durable = "true"),
            exchange = @Exchange(name = EventPublisher.EXCHANGE, type = ExchangeTypes.TOPIC),
            key = "ai.#"), concurrency = "1")
    public void onRequest(final String message) {
        try {
            String[] parts = message.split("\\|");
            long postId = Long.parseLong(parts[0]);
            long commentId = parts.length > 1 ? Long.parseLong(parts[1]) : 0;
            answer(postId, commentId);
        } catch (RuntimeException e) {
            LOG.warn("vBot dropped request '{}': {}", message, e.toString());
        }
    }

    void answer(final long postId, final long commentId) {
        User vbot = userRepository.findByUsername(VbotPublisher.USERNAME);
        if (vbot == null) {
            LOG.warn("There is no '{}' user in the database; import the latest db_backup.sql", VbotPublisher.USERNAME);
            return;
        }
        Post post = postRepository.findWithAuthor(postId);
        if (post == null) {
            return; // deleted in the meantime
        }
        Comment comment = commentId > 0 ? commentRepository.findWithAuthor(commentId) : null;
        User asker = comment != null ? comment.getAuthor() : post.getAuthor();

        String reply;
        try {
            reply = aiService.vbotReply(post.getAuthor().getName(), post.getBody(),
                    comment != null ? asker.getName() : null, comment != null ? comment.getBody() : null);
            replied.incrementAndGet();
        } catch (OllamaClient.AiUnavailableException e) {
            reply = OFFLINE_REPLY;
            offline.incrementAndGet();
        }
        postService.comment(vbot, postId, reply);
        // the post's author is notified by comment(); tell the commenter who asked too
        if (!asker.getId().equals(post.getAuthor().getId())) {
            eventPublisher.publish(new SocialEvent(NotificationType.COMMENT, vbot.getId(), asker.getId(), postId));
        }
        LOG.info("vBot answered post {} ({} chars)", postId, reply.length());
    }

    public long getReplied() {
        return replied.get();
    }

    public long getOffline() {
        return offline.get();
    }
}
