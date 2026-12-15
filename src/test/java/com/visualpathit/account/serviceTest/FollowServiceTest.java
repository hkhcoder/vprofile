package com.visualpathit.account.serviceTest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.visualpathit.account.messaging.EventPublisher;
import com.visualpathit.account.model.User;
import com.visualpathit.account.repository.FollowRepository;
import com.visualpathit.account.repository.UserRepository;
import com.visualpathit.account.service.FollowService;
import com.visualpathit.account.service.PostService;
import com.visualpathit.account.service.ProfileService;

@ExtendWith(MockitoExtension.class)
class FollowServiceTest {

    @Mock
    private FollowRepository followRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private ProfileService profileService;
    @Mock
    private EventPublisher eventPublisher;

    @InjectMocks
    private FollowService followService;

    private static User user(final long id) {
        User u = new User();
        u.setId(id);
        return u;
    }

    @Test
    void youCannotFollowYourself() {
        assertThrows(PostService.PostException.class, () -> followService.toggle(user(3), 3));
    }

    @Test
    void followSendsEventAndDropsBothCachedProfiles() {
        when(userRepository.findById(8L)).thenReturn(user(8));
        when(followRepository.unfollow(3L, 8L)).thenReturn(0);
        when(followRepository.follow(3L, 8L)).thenReturn(1);
        when(followRepository.countByFolloweeId(8L)).thenReturn(12L);

        FollowService.FollowResult r = followService.toggle(user(3), 8);

        assertTrue(r.following());
        assertEquals(12, r.followers());
        verify(eventPublisher).publish(any());
        verify(profileService).evict(3L);
        verify(profileService).evict(8L);
    }

    @Test
    void secondClickUnfollows() {
        when(userRepository.findById(8L)).thenReturn(user(8));
        when(followRepository.unfollow(3L, 8L)).thenReturn(1);

        FollowService.FollowResult r = followService.toggle(user(3), 8);

        assertFalse(r.following());
        verify(eventPublisher, never()).publish(any());
    }
}
