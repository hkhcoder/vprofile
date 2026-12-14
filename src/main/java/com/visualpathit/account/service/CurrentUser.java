package com.visualpathit.account.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;

import com.visualpathit.account.model.User;
import com.visualpathit.account.repository.UserRepository;

/** The logged-in user as a database entity, looked up once per request. */
@Component
public class CurrentUser {

    private static final String ATTR = CurrentUser.class.getName();

    @Autowired
    private SecurityService securityService;

    @Autowired
    private UserRepository userRepository;

    /** The logged-in user, or null for anonymous visitors. */
    public User get() {
        String username = securityService.findLoggedInUsername();
        if (username == null) {
            return null;
        }
        RequestAttributes attrs = RequestContextHolder.getRequestAttributes();
        if (attrs != null) {
            Object cached = attrs.getAttribute(ATTR, RequestAttributes.SCOPE_REQUEST);
            if (cached instanceof User u && username.equals(u.getUsername())) {
                return u;
            }
        }
        User user = userRepository.findByUsername(username);
        if (attrs != null && user != null) {
            attrs.setAttribute(ATTR, user, RequestAttributes.SCOPE_REQUEST);
        }
        return user;
    }

    /** Same as {@link #get()} but fails when nobody is logged in. */
    public User require() {
        User user = get();
        if (user == null) {
            throw new IllegalStateException("Not logged in");
        }
        return user;
    }
}
