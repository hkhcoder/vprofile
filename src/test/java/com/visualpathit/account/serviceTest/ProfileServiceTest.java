package com.visualpathit.account.serviceTest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.visualpathit.account.model.User;
import com.visualpathit.account.repository.FollowRepository;
import com.visualpathit.account.repository.PostRepository;
import com.visualpathit.account.repository.UserRepository;
import com.visualpathit.account.service.ProfileService;
import com.visualpathit.account.utils.MemcachedUtils;
import com.visualpathit.account.view.UserProfile;

/** The Memcached demo: first read from MySQL, then from the cache. */
@ExtendWith(MockitoExtension.class)
class ProfileServiceTest {

    @Mock
    private MemcachedUtils memcached;
    @Mock
    private UserRepository userRepository;
    @Mock
    private PostRepository postRepository;
    @Mock
    private FollowRepository followRepository;

    @InjectMocks
    private ProfileService profileService;

    private static User admin() {
        User u = new User();
        u.setId(7L);
        u.setUsername("admin_vp");
        u.setDisplayName("vProfile Admin");
        return u;
    }

    @Test
    void cacheHitDoesNotTouchMySql() {
        UserProfile cached = UserProfile.of(admin(), 5, 40, 25);
        when(memcached.get("vprofile:user:7")).thenReturn(cached);

        ProfileService.Lookup r = profileService.get(7);

        assertTrue(r.isFromCache());
        assertEquals(ProfileService.FROM_CACHE, r.getSource());
        verify(userRepository, never()).findById(anyLong());
    }

    @Test
    void cacheMissReadsMySqlAndFillsTheCache() {
        when(userRepository.findById(7L)).thenReturn(admin());
        when(postRepository.countByAuthorId(7L)).thenReturn(5L);
        when(followRepository.countByFolloweeId(7L)).thenReturn(40L);
        when(memcached.set(eq("vprofile:user:7"), anyInt(), any())).thenReturn(true);

        ProfileService.Lookup r = profileService.get(7);

        assertFalse(r.isFromCache());
        assertEquals(ProfileService.FROM_DB, r.getSource());
        assertEquals("vProfile Admin", r.getProfile().getName());
        assertEquals(40, r.getProfile().getFollowerCount());
    }

    @Test
    void memcachedDownStillWorks() {
        when(userRepository.findById(7L)).thenReturn(admin());
        when(memcached.set(any(), anyInt(), any())).thenReturn(false);

        assertEquals(ProfileService.CACHE_DOWN, profileService.get(7).getSource());
    }

    @Test
    void unknownUserGivesNull() {
        assertNull(profileService.get(404));
    }
}
