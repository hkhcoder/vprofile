package com.visualpathit.account.controller;

import java.net.InetAddress;
import java.net.UnknownHostException;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import com.visualpathit.account.model.User;
import com.visualpathit.account.service.CurrentUser;
import com.visualpathit.account.service.NotificationService;
import com.visualpathit.account.view.UserSummary;

/**
 * Adds what every page header and footer needs: the logged-in user ("me"), the unread
 * notification count, and the name of the app server that built the page (handy when
 * several app servers sit behind a load balancer).
 */
@ControllerAdvice(assignableTypes = {UserController.class, FeedController.class, ProfileController.class,
        PeopleController.class, NotificationController.class, RabbitMqController.class,
        AiController.class})
public class GlobalModelAdvice {

    private static final String SERVER_NAME = hostName();

    @Autowired
    private CurrentUser currentUser;

    @Autowired
    private NotificationService notificationService;

    @ModelAttribute
    public void common(final Model model) {
        model.addAttribute("serverName", SERVER_NAME);
        User me = currentUser.get();
        if (me != null) {
            model.addAttribute("me", UserSummary.of(me));
            model.addAttribute("unreadCount", notificationService.unreadCount(me.getId()));
        }
    }

    private static String hostName() {
        try {
            return InetAddress.getLocalHost().getHostName();
        } catch (UnknownHostException e) {
            return "unknown";
        }
    }
}
