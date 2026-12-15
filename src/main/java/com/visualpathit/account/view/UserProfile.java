package com.visualpathit.account.view;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.visualpathit.account.model.User;

/**
 * Everything shown in a profile header. This object is what gets stored in Memcached,
 * so it is a plain Serializable class with no Hibernate proxies inside.
 */
public class UserProfile implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private String username;
    private String name;
    private String email;
    private String bio;
    private String location;
    private String jobTitle;
    private String skills;
    private Long avatarImageId;
    private Long coverImageId;
    private LocalDateTime joinedAt;
    private long postCount;
    private long followerCount;
    private long followingCount;

    public static UserProfile of(final User u, final long posts, final long followers, final long following) {
        UserProfile p = new UserProfile();
        p.id = u.getId();
        p.username = u.getUsername();
        p.name = u.getName();
        p.email = u.getUserEmail();
        p.bio = u.getBio();
        p.location = u.getLocation();
        p.jobTitle = u.getJobTitle();
        p.skills = u.getSkills();
        p.avatarImageId = u.getAvatarImageId();
        p.coverImageId = u.getCoverImageId();
        p.joinedAt = u.getCreatedAt();
        p.postCount = posts;
        p.followerCount = followers;
        p.followingCount = following;
        return p;
    }

    public UserSummary getSummary() {
        return new UserSummary(id, username, name, jobTitle, location, avatarImageId);
    }

    /** Skills as a list, split on commas. */
    public List<String> getSkillList() {
        List<String> list = new ArrayList<>();
        if (skills != null) {
            for (String s : skills.split(",")) {
                if (!s.isBlank()) {
                    list.add(s.trim());
                }
            }
        }
        return list;
    }

    public String getJoined() {
        return joinedAt == null ? "" : TimeAgo.monthYear(joinedAt);
    }

    public Long getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public String getBio() {
        return bio;
    }

    public String getLocation() {
        return location;
    }

    public String getJobTitle() {
        return jobTitle;
    }

    public String getSkills() {
        return skills;
    }

    public Long getAvatarImageId() {
        return avatarImageId;
    }

    public Long getCoverImageId() {
        return coverImageId;
    }

    public LocalDateTime getJoinedAt() {
        return joinedAt;
    }

    public long getPostCount() {
        return postCount;
    }

    public long getFollowerCount() {
        return followerCount;
    }

    public long getFollowingCount() {
        return followingCount;
    }
}
