package com.visualpathit.account.service;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

public interface SecurityService {

    /** Username of the logged-in user, or null for anonymous visitors. */
    String findLoggedInUsername();

    /** Logs the user in and stores the login in the HTTP session (used right after registration). */
    void autologin(String username, String password, HttpServletRequest request, HttpServletResponse response);
}
