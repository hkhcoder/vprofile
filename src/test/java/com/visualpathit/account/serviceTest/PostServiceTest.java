package com.visualpathit.account.serviceTest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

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
import com.visualpathit.account.service.ImageService;
import com.visualpathit.account.service.PostService;
import com.visualpathit.account.service.ProfileService;

@ExtendWith(MockitoExtension.class)
class PostServiceTest {

    @Mock
    private PostRepository postRepository;
    @Mock
    private PostLikeRepository likeRepository;
    @Mock
    private CommentRepository commentRepository;
    @Mock
    private ImageService imageService;
    @Mock
    private ProfileService profileService;
    @Mock
    private EventPublisher eventPublisher;
    @Mock
    private VbotPublisher vbotPublisher;

    @InjectMocks
    private PostService postService;

    private User me;
    private User author;
    private Post post;

    private static User user(final long id) {
        User u = new User();
        u.setId(id);
        u.setUsername("user" + id);
        return u;
    }

    @BeforeEach
    void setUp() {
        me = user(1);
        author = user(2);
        post = new Post();
        post.setId(10L);
        post.setAuthor(author);
        post.setLikeCount(4);
    }

    @Test
    void emptyPostIsRejected() {
        assertThrows(PostService.PostException.class, () -> postService.create(me, "   ", null));
    }

    @Test
    void tooLongPostIsRejected() {
        String text = "x".repeat(PostService.MAX_POST_LENGTH + 1);
        assertThrows(PostService.PostException.class, () -> postService.create(me, text, null));
    }

    @Test
    void newPostIsSavedAndProfileCacheDropped() {
        Post saved = postService.create(me, "  Hello vProfile!  ", null);
        assertEquals("Hello vProfile!", saved.getBody());
        verify(postRepository).save(saved);
        verify(profileService).evict(1L);
    }

    @Test
    void likingSendsANotificationEvent() {
        when(postRepository.findById(10L)).thenReturn(Optional.of(post));
        when(likeRepository.unlike(1L, 10L)).thenReturn(0);
        when(likeRepository.like(1L, 10L)).thenReturn(1);

        PostService.LikeResult r = postService.toggleLike(me, 10L);

        assertTrue(r.liked());
        verify(postRepository).addLikes(10L, 1);
        ArgumentCaptor<SocialEvent> event = ArgumentCaptor.forClass(SocialEvent.class);
        verify(eventPublisher).publish(event.capture());
        assertEquals(NotificationType.LIKE, event.getValue().getType());
        assertEquals(2, event.getValue().getRecipientId());
    }

    @Test
    void secondClickUnlikesWithoutEvent() {
        when(postRepository.findById(10L)).thenReturn(Optional.of(post));
        when(likeRepository.unlike(1L, 10L)).thenReturn(1);

        PostService.LikeResult r = postService.toggleLike(me, 10L);

        assertFalse(r.liked());
        verify(postRepository).addLikes(10L, -1);
        verify(eventPublisher, never()).publish(any());
    }

    @Test
    void commentIsSavedCountedAndNotified() {
        when(postRepository.findById(10L)).thenReturn(Optional.of(post));
        postService.comment(me, 10L, "Nice work!");
        verify(commentRepository).save(any(Comment.class));
        verify(postRepository).addComments(10L, 1);
        verify(eventPublisher).publish(any(SocialEvent.class));
    }

    @Test
    void emptyCommentIsRejected() {
        assertThrows(PostService.PostException.class, () -> postService.comment(me, 10L, " "));
    }

    @Test
    void onlyTheAuthorCanDelete() {
        when(postRepository.findById(10L)).thenReturn(Optional.of(post));
        assertFalse(postService.delete(me, 10L));
        verify(postRepository, never()).delete(any());
        assertTrue(postService.delete(author, 10L));
        verify(postRepository).delete(post);
    }

    @Test
    void mentioningVbotInACommentAsksVbot() {
        when(postRepository.findById(10L)).thenReturn(Optional.of(post));
        when(commentRepository.save(any(Comment.class))).thenAnswer(inv -> {
            Comment c = inv.getArgument(0);
            ReflectionTestUtils.setField(c, "id", 55L);
            return c;
        });
        postService.comment(me, 10L, "@vbot how do I roll back a deployment?");
        verify(vbotPublisher).request(10L, 55L);
    }

    @Test
    void mentioningVbotInAPostAsksVbot() {
        when(postRepository.save(any(Post.class))).thenAnswer(inv -> {
            Post p = inv.getArgument(0);
            p.setId(77L);
            return p;
        });
        postService.create(me, "Hey @VBot, what is a sidecar container?", null);
        verify(vbotPublisher).request(77L, 0L);
    }

    @Test
    void vbotDoesNotAnswerItself() {
        User vbot = user(64);
        vbot.setUsername(VbotPublisher.USERNAME);
        when(postRepository.findById(10L)).thenReturn(Optional.of(post));
        postService.comment(vbot, 10L, "Ask @vbot anything!");
        verify(vbotPublisher, never()).request(anyLong(), anyLong());
    }

    @Test
    void noMentionNoRequest() {
        when(postRepository.findById(10L)).thenReturn(Optional.of(post));
        postService.comment(me, 10L, "Write to me at me@vbot.example");
        verify(vbotPublisher, never()).request(anyLong(), anyLong());
    }
}
