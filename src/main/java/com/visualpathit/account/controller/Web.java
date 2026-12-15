package com.visualpathit.account.controller;

import jakarta.servlet.http.HttpServletRequest;

/** Small helpers shared by the controllers. */
final class Web {

    private Web() {
    }

    /** True when the browser's JavaScript asked for JSON (like/follow buttons). */
    static boolean wantsJson(final HttpServletRequest request) {
        String accept = request.getHeader("Accept");
        return accept != null && accept.contains("application/json");
    }

    /**
     * A local path to go back to after a form post. Anything that is not a plain local path
     * (for example "//evil.example" or "https://...") falls back to the default, so the
     * parameter cannot be used to send users to another site.
     */
    static String safeReturn(final String returnTo, final String fallback) {
        if (returnTo == null || !returnTo.startsWith("/") || returnTo.startsWith("//")
                || returnTo.contains("\\") || returnTo.contains("\r") || returnTo.contains("\n")) {
            return fallback;
        }
        return returnTo;
    }

    /** Drops any #fragment, so a new one can be appended. */
    static String withoutFragment(final String path) {
        int i = path.indexOf('#');
        return i < 0 ? path : path.substring(0, i);
    }
}
