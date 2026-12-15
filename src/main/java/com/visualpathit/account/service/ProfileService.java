package com.visualpathit.account.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.visualpathit.account.model.User;
import com.visualpathit.account.repository.FollowRepository;
import com.visualpathit.account.repository.PostRepository;
import com.visualpathit.account.repository.UserRepository;
import com.visualpathit.account.utils.MemcachedUtils;
import com.visualpathit.account.view.UserProfile;

/**
 * Profile headers (name, bio, counts) with a Memcached cache in front of MySQL.
 * The first read of a profile comes from MySQL and is stored in Memcached for 15 minutes;
 * later reads come from the cache until the profile changes.
 */
@Service
public class ProfileService {

    public static final int TTL_SECONDS = 900;

    public static final String FROM_CACHE = "Data is From Cache";
    public static final String FROM_DB = "Data is From DB and Data Inserted In Cache !!";
    public static final String CACHE_DOWN = "Memcached Connection Failure !!";

    /** A profile plus where it came from. */
    public static final class Lookup {
        private final UserProfile profile;
        private final boolean fromCache;
        private final String source;

        Lookup(final UserProfile profile, final boolean fromCache, final String source) {
            this.profile = profile;
            this.fromCache = fromCache;
            this.source = source;
        }

        public UserProfile getProfile() {
            return profile;
        }

        public boolean isFromCache() {
            return fromCache;
        }

        /** One of FROM_CACHE, FROM_DB or CACHE_DOWN. */
        public String getSource() {
            return source;
        }
    }

    @Autowired
    private MemcachedUtils memcached;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PostRepository postRepository;

    @Autowired
    private FollowRepository followRepository;

    public static String key(final long userId) {
        return "vprofile:user:" + userId;
    }

    /** Profile for the user id, or null if there is no such user. */
    @Transactional(readOnly = true)
    public Lookup get(final long userId) {
        Object cached = memcached.get(key(userId));
        if (cached instanceof UserProfile p) {
            return new Lookup(p, true, FROM_CACHE);
        }
        User user = userRepository.findById(userId);
        if (user == null) {
            return null;
        }
        UserProfile profile = UserProfile.of(user,
                postRepository.countByAuthorId(userId),
                followRepository.countByFolloweeId(userId),
                followRepository.countByFollowerId(userId));
        boolean stored = memcached.set(key(userId), TTL_SECONDS, profile);
        return new Lookup(profile, false, stored ? FROM_DB : CACHE_DOWN);
    }

    /** Drops the cached profile so the next read comes from MySQL. */
    public void evict(final long userId) {
        memcached.delete(key(userId));
    }
}
