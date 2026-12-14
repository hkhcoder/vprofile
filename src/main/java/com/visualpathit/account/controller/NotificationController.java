package com.visualpathit.account.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import com.visualpathit.account.service.CurrentUser;
import com.visualpathit.account.service.NotificationService;

@Controller
public class NotificationController {

    @Autowired
    private CurrentUser currentUser;

    @Autowired
    private NotificationService notificationService;

    @GetMapping("/notifications")
    public String notifications(final Model model) {
        model.addAttribute("notifications", notificationService.latestAndMarkRead(currentUser.require().getId()));
        model.addAttribute("unreadCount", 0L);
        return "notifications";
    }
}
