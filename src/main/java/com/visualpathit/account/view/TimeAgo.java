package com.visualpathit.account.view;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Short relative times such as "just now", "5m", "3h", "2d" or "Mar 4". */
public final class TimeAgo {

    private static final DateTimeFormatter SAME_YEAR = DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH);
    private static final DateTimeFormatter OTHER_YEAR = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter MONTH_YEAR = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH);
    private static final int DAYS_SHOWN_RELATIVE = 7;

    private TimeAgo() {
    }

    public static String of(final LocalDateTime time) {
        return of(time, LocalDateTime.now());
    }

    public static String of(final LocalDateTime time, final LocalDateTime now) {
        if (time == null) {
            return "";
        }
        Duration d = Duration.between(time, now);
        if (d.toMinutes() < 1) {
            return "just now";
        }
        if (d.toHours() < 1) {
            return d.toMinutes() + "m";
        }
        if (d.toDays() < 1) {
            return d.toHours() + "h";
        }
        if (d.toDays() < DAYS_SHOWN_RELATIVE) {
            return d.toDays() + "d";
        }
        return time.getYear() == now.getYear() ? SAME_YEAR.format(time) : OTHER_YEAR.format(time);
    }

    public static String monthYear(final LocalDateTime time) {
        return MONTH_YEAR.format(time);
    }
}
