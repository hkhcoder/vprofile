package com.visualpathit.account.service;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.visualpathit.account.messaging.EventPublisher;
import com.visualpathit.account.messaging.SocialEvent;
import com.visualpathit.account.model.NotificationType;
import com.visualpathit.account.model.User;
import com.visualpathit.account.repository.FollowRepository;
import com.visualpathit.account.repository.UserRepository;
import com.visualpathit.account.view.UserSummary;

/** Following people, plus the lists of people shown on the People pages. */
@Service
public class FollowService {

    public static final int SEARCH_LIMIT = 30;

    /** Result of a follow/unfollow click. */
    public record FollowResult(boolean following, long followers) {
    }

    @Autowired
    private FollowRepository followRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ProfileService profileService;

    @Autowired
    private EventPublisher eventPublisher;

    @Transactional
    public FollowResult toggle(final User me, final long targetId) {
        if (me.getId() == targetId) {
            throw new PostService.PostException("You can't follow yourself.");
        }
        if (userRepository.findById(targetId) == null) {
            throw new PostService.PostException("That user no longer exists.");
        }
        boolean following;
        if (followRepository.unfollow(me.getId(), targetId) > 0) {
            following = false;
        } else {
            following = true;
            if (followRepository.follow(me.getId(), targetId) > 0) {
                eventPublisher.publish(new SocialEvent(NotificationType.FOLLOW, me.getId(), targetId, null));
            }
        }
        profileService.evict(me.getId());
        profileService.evict(targetId);
        return new FollowResult(following, followRepository.countByFolloweeId(targetId));
    }

    @Transactional(readOnly = true)
    public boolean isFollowing(final long followerId, final long followeeId) {
        return followRepository.existsByFollowerIdAndFolloweeId(followerId, followeeId);
    }

    @Transactional(readOnly = true)
    public long followingCount(final long userId) {
        return followRepository.countByFollowerId(userId);
    }

    @Transactional(readOnly = true)
    public List<UserSummary> suggestions(final User me, final int max) {
        return withFlags(me, userRepository.suggestions(me.getId(), max));
    }

    @Transactional(readOnly = true)
    public List<UserSummary> search(final User me, final String query) {
        return withFlags(me, userRepository.search(query.strip(), Limit.of(SEARCH_LIMIT)));
    }

    @Transactional(readOnly = true)
    public List<UserSummary> followers(final User me, final long userId) {
        return withFlags(me, userRepository.followersOf(userId));
    }

    @Transactional(readOnly = true)
    public List<UserSummary> following(final User me, final long userId) {
        return withFlags(me, userRepository.followedBy(userId));
    }

    private List<UserSummary> withFlags(final User me, final List<User> users) {
        if (users.isEmpty()) {
            return List.of();
        }
        Set<Long> followed = new HashSet<>(followRepository.followedAmong(me.getId(),
                users.stream().map(User::getId).toList()));
        return users.stream().map(u -> {
            UserSummary s = UserSummary.of(u);
            s.setFollowedByMe(followed.contains(u.getId()));
            return s;
        }).toList();
    }
}
