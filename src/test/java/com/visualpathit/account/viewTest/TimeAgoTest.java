package com.visualpathit.account.viewTest;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.visualpathit.account.model.User;
import com.visualpathit.account.view.TimeAgo;
import com.visualpathit.account.view.UserSummary;

class TimeAgoTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 14, 12, 0);

    @Test
    void shortRelativeTimes() {
        assertEquals("just now", TimeAgo.of(NOW.minusSeconds(20), NOW));
        assertEquals("5m", TimeAgo.of(NOW.minusMinutes(5), NOW));
        assertEquals("3h", TimeAgo.of(NOW.minusHours(3), NOW));
        assertEquals("2d", TimeAgo.of(NOW.minusDays(2), NOW));
        assertEquals("Nov 20", TimeAgo.of(LocalDateTime.of(2026, 11, 20, 9, 0), NOW));
        assertEquals("Mar 4, 2025", TimeAgo.of(LocalDateTime.of(2025, 3, 4, 9, 0), NOW));
        assertEquals("", TimeAgo.of(null, NOW));
    }

    @Test
    void initialsAndColours() {
        User u = new User();
        u.setId(9L);
        u.setUsername("priya_sharma");
        assertEquals("PS", UserSummary.of(u).getInitials());
        u.setDisplayName("Liam O'Connor");
        assertEquals("LO", UserSummary.of(u).getInitials());
        assertEquals(1, UserSummary.of(u).getColorIndex());
    }
}
