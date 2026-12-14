package com.visualpathit.account.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.visualpathit.account.model.User;
import com.visualpathit.account.service.CurrentUser;
import com.visualpathit.account.service.FollowService;

/** Search people, or browse suggestions when the search box is empty. */
@Controller
public class PeopleController {

    private static final int SUGGESTIONS = 24;
    private static final int MAX_QUERY = 60;

    @Autowired
    private CurrentUser currentUser;

    @Autowired
    private FollowService followService;

    @GetMapping("/people")
    public String people(@RequestParam(value = "q", required = false) final String q, final Model model) {
        User me = currentUser.require();
        String query = q == null ? "" : q.strip();
        if (query.length() > MAX_QUERY) {
            query = query.substring(0, MAX_QUERY);
        }
        if (query.isEmpty()) {
            model.addAttribute("title", "People you may know");
            model.addAttribute("people", followService.suggestions(me, SUGGESTIONS));
            model.addAttribute("emptyText", "You already follow everyone. Impressive!");
        } else {
            model.addAttribute("title", "Search results for “" + query + "”");
            model.addAttribute("people", followService.search(me, query));
            model.addAttribute("emptyText", "Nobody matches that search.");
        }
        model.addAttribute("q", query);
        model.addAttribute("showSearch", true);
        return "people";
    }
}
