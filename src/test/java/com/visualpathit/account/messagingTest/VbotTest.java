package com.visualpathit.account.messagingTest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.amqp.AmqpConnectException;
import org.springframework.amqp.core.AmqpTemplate;
import org.springframework.test.util.ReflectionTestUtils;

import com.visualpathit.account.ai.AiService;
import com.visualpathit.account.ai.OllamaClient;
import com.visualpathit.account.messaging.EventPublisher;
import com.visualpathit.account.messaging.SocialEvent;
import com.visualpathit.account.messaging.VbotListener;
import com.visualpathit.account.messaging.VbotPublisher;
import com.visualpathit.account.model.Comment;
import com.visualpathit.account.model.Post;
import com.visualpathit.account.model.User;
import com.visualpathit.account.repository.CommentRepository;
import com.visualpathit.account.repository.PostRepository;
import com.visualpathit.account.repository.UserRepository;
import com.visualpathit.account.service.PostService;

class VbotTest {

    private AiService ai;
    private PostService posts;
    private PostRepository postRepository;
    private CommentRepository commentRepository;
    private UserRepository userRepository;
    private EventPublisher events;
    private VbotListener listener;
    private User vbot;
    private User author;
    private Post post;

    private static User user(final long id, final String username) {
        User u = new User();
        u.setId(id);
        u.setUsername(username);
        u.setDisplayName(username);
        return u;
    }

    @BeforeEach
    void setUp() {
        ai = mock(AiService.class);
        posts = mock(PostService.class);
        postRepository = mock(PostRepository.class);
        commentRepository = mock(CommentRepository.class);
        userRepository = mock(UserRepository.class);
        events = mock(EventPublisher.class);
        listener = new VbotListener();
        ReflectionTestUtils.setField(listener, "aiService", ai);
        ReflectionTestUtils.setField(listener, "postService", posts);
        ReflectionTestUtils.setField(listener, "postRepository", postRepository);
        ReflectionTestUtils.setField(listener, "commentRepository", commentRepository);
        ReflectionTestUtils.setField(listener, "userRepository", userRepository);
        ReflectionTestUtils.setField(listener, "eventPublisher", events);
        vbot = user(64, "vbot");
        author = user(2, "priya");
        post = new Post();
        post.setId(10L);
        post.setAuthor(author);
        post.setBody("@vbot what is a pod?");
        when(userRepository.findByUsername("vbot")).thenReturn(vbot);
        when(postRepository.findWithAuthor(10L)).thenReturn(post);
    }

    @Test
    void mentions() {
        assertTrue(VbotPublisher.mentionsVbot("@vbot hi"));
        assertTrue(VbotPublisher.mentionsVbot("Hey @VBot, what is Helm?"));
        assertTrue(VbotPublisher.mentionsVbot("(@vbot)"));
        assertFalse(VbotPublisher.mentionsVbot("mail me@vbot.example"));
        assertFalse(VbotPublisher.mentionsVbot("@vbotx is someone else"));
        assertFalse(VbotPublisher.mentionsVbot("vbot without the at sign"));
        assertFalse(VbotPublisher.mentionsVbot(null));
    }

    @Test
    void publisherSendsPostAndCommentIds() {
        AmqpTemplate amqp = mock(AmqpTemplate.class);
        VbotPublisher publisher = new VbotPublisher(amqp);
        publisher.request(10L, 55L);
        verify(amqp).convertAndSend(EventPublisher.EXCHANGE, VbotPublisher.ROUTING_KEY, "10|55");
        assertEquals(1, publisher.getRequested());
    }

    @Test
    void withoutRabbitMqTheRequestIsSkipped() {
        AmqpTemplate amqp = mock(AmqpTemplate.class);
        doThrow(new AmqpConnectException(new java.net.ConnectException("refused")))
                .when(amqp).convertAndSend(anyString(), anyString(), any(Object.class));
        VbotPublisher publisher = new VbotPublisher(amqp);
        publisher.request(10L, 0L);
        assertEquals(1, publisher.getSkipped());
    }

    @Test
    void vbotAnswersAPostAsAComment() {
        when(ai.vbotReply("priya", "@vbot what is a pod?", null, null)).thenReturn("The smallest deployable unit.");
        listener.onRequest("10|0");
        verify(posts).comment(vbot, 10L, "The smallest deployable unit.");
        verify(events, never()).publish(any(SocialEvent.class)); // comment() notifies the author
        assertEquals(1, listener.getReplied());
    }

    @Test
    void vbotAnswersACommentAndNotifiesTheCommenter() {
        User marcus = user(3, "marcus");
        Comment c = new Comment();
        c.setAuthor(marcus);
        c.setBody("@vbot and a deployment?");
        when(commentRepository.findWithAuthor(55L)).thenReturn(c);
        when(ai.vbotReply("priya", "@vbot what is a pod?", "marcus", "@vbot and a deployment?")).thenReturn("It manages pods.");
        listener.onRequest("10|55");
        verify(posts).comment(vbot, 10L, "It manages pods.");
        ArgumentCaptor<SocialEvent> event = ArgumentCaptor.forClass(SocialEvent.class);
        verify(events).publish(event.capture());
        assertEquals(3, event.getValue().getRecipientId());
        assertEquals(64, event.getValue().getActorId());
    }

    @Test
    void whenTheAiIsDownVbotSaysSo() {
        when(ai.vbotReply(anyString(), anyString(), any(), any()))
                .thenThrow(new OllamaClient.AiUnavailableException("offline"));
        listener.onRequest("10|0");
        ArgumentCaptor<String> text = ArgumentCaptor.forClass(String.class);
        verify(posts).comment(eq(vbot), eq(10L), text.capture());
        assertTrue(text.getValue().contains("can't think right now"));
        assertEquals(1, listener.getOffline());
    }

    @Test
    void aDeletedPostOrGarbageIsIgnored() {
        listener.onRequest("99|0");
        listener.onRequest("not a number");
        verify(posts, never()).comment(any(), anyLong(), anyString());
    }
}
