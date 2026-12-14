package com.visualpathit.account.view;

import java.io.Serializable;

import com.visualpathit.account.model.User;

/** The few user fields every card, comment and notification needs. */
public class UserSummary implements Serializable {

    private static final long serialVersionUID = 1L;

    private static final int COLOR_COUNT = 8;

    private final Long id;
    private final String username;
    private final String name;
    private final String jobTitle;
    private final String location;
    private final Long avatarImageId;
    private boolean followedByMe;

    public UserSummary(final Long id, final String username, final String name, final String jobTitle,
                       final String location, final Long avatarImageId) {
        this.id = id;
        this.username = username;
        this.name = name;
        this.jobTitle = jobTitle;
        this.location = location;
        this.avatarImageId = avatarImageId;
    }

    public static UserSummary of(final User u) {
        return new UserSummary(u.getId(), u.getUsername(), u.getName(), u.getJobTitle(), u.getLocation(),
                u.getAvatarImageId());
    }

    /** Up to two initials, used when the user has no avatar picture. */
    public String getInitials() {
        String[] parts = (name == null ? "?" : name.trim()).split("[\\s._-]+");
        StringBuilder sb = new StringBuilder();
        for (String p : parts) {
            if (!p.isEmpty() && sb.length() < 2) {
                sb.append(Character.toUpperCase(p.charAt(0)));
            }
        }
        return sb.length() == 0 ? "?" : sb.toString();
    }

    /** Stable colour (0-7) for the initials badge. */
    public int getColorIndex() {
        return id == null ? 0 : (int) (Math.abs(id) % COLOR_COUNT);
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

    public String getJobTitle() {
        return jobTitle;
    }

    public String getLocation() {
        return location;
    }

    public Long getAvatarImageId() {
        return avatarImageId;
    }

    public boolean isFollowedByMe() {
        return followedByMe;
    }

    public void setFollowedByMe(final boolean followedByMe) {
        this.followedByMe = followedByMe;
    }
}
