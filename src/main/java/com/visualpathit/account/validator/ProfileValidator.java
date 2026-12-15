package com.visualpathit.account.validator;

import java.util.regex.Pattern;

import com.visualpathit.account.model.User;

/** Length and format rules for the "Edit profile" form. */
public final class ProfileValidator {

    public static final int MAX_NAME = 60;
    public static final int MAX_EMAIL = 120;
    public static final int MAX_JOB = 80;
    public static final int MAX_LOCATION = 80;
    public static final int MAX_BIO = 280;
    public static final int MAX_SKILLS = 200;

    private static final Pattern EMAIL = Pattern.compile("[^@\\s]+@[^@\\s]+\\.[^@\\s]+");

    private ProfileValidator() {
    }

    public static boolean isEmail(final String s) {
        return s.length() <= MAX_EMAIL && EMAIL.matcher(s).matches();
    }

    /** First problem found, or null when the form is fine. */
    public static String check(final User f) {
        if (tooLong(f.getDisplayName(), MAX_NAME)) {
            return "Name can be up to " + MAX_NAME + " characters.";
        }
        if (f.getUserEmail() != null && !isEmail(f.getUserEmail())) {
            return "That email address doesn't look right.";
        }
        if (tooLong(f.getJobTitle(), MAX_JOB)) {
            return "Job title can be up to " + MAX_JOB + " characters.";
        }
        if (tooLong(f.getLocation(), MAX_LOCATION)) {
            return "Location can be up to " + MAX_LOCATION + " characters.";
        }
        if (tooLong(f.getBio(), MAX_BIO)) {
            return "Bio can be up to " + MAX_BIO + " characters.";
        }
        if (tooLong(f.getSkills(), MAX_SKILLS)) {
            return "Skills can be up to " + MAX_SKILLS + " characters.";
        }
        return null;
    }

    private static boolean tooLong(final String s, final int max) {
        return s != null && s.length() > max;
    }
}
