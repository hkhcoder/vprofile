package com.visualpathit.account.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** The returnTo parameter must never send users to another site. */
class WebTest {

    @Test
    void localPathsAreKept() {
        assertEquals("/u/12", Web.safeReturn("/u/12", "/welcome"));
        assertEquals("/welcome?before=40", Web.safeReturn("/welcome?before=40", "/welcome"));
    }

    @Test
    void otherSitesAreRejected() {
        assertEquals("/welcome", Web.safeReturn("https://evil.example", "/welcome"));
        assertEquals("/welcome", Web.safeReturn("//evil.example/x", "/welcome"));
        assertEquals("/welcome", Web.safeReturn("/\\evil.example", "/welcome"));
        assertEquals("/welcome", Web.safeReturn("/ok\r\nSet-Cookie: x=1", "/welcome"));
        assertEquals("/welcome", Web.safeReturn(null, "/welcome"));
    }

    @Test
    void fragmentIsRemoved() {
        assertEquals("/welcome", Web.withoutFragment("/welcome#post-5"));
    }
}
