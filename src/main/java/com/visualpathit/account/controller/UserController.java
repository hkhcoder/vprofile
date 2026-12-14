package com.visualpathit.account.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.visualpathit.account.UserNotFoundException;
import com.visualpathit.account.model.User;
import com.visualpathit.account.service.ProfileService;
import com.visualpathit.account.service.SecurityService;
import com.visualpathit.account.service.UserService;
import com.visualpathit.account.validator.UserValidator;
import com.visualpathit.account.view.UserSummary;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** Login, registration and the course demo pages /users and /users/{id} (Memcached). */
@Controller
public class UserController {

    @Autowired
    private UserService userService;

    @Autowired
    private SecurityService securityService;

    @Autowired
    private UserValidator userValidator;

    @Autowired
    private ProfileService profileService;

    @GetMapping({"/", "/index"})
    public String home() {
        return "redirect:/welcome";
    }

    /** The login form. Spring Security itself handles POST /login and POST /logout. */
    @GetMapping("/login")
    public String login(final Model model,
                        @RequestParam(value = "error", required = false) final String error,
                        @RequestParam(value = "logout", required = false) final String logout) {
        if (securityService.findLoggedInUsername() != null) {
            return "redirect:/welcome";
        }
        if (error != null) {
            model.addAttribute("error", "Invalid username or password.");
        }
        if (logout != null) {
            model.addAttribute("message", "You have been logged out.");
        }
        return "login";
    }

    @GetMapping("/registration")
    public String registration(final Model model) {
        if (securityService.findLoggedInUsername() != null) {
            return "redirect:/welcome";
        }
        model.addAttribute("userForm", new User());
        return "registration";
    }

    @PostMapping("/registration")
    public String registration(@ModelAttribute("userForm") final User userForm, final BindingResult bindingResult,
                               final HttpServletRequest request, final HttpServletResponse response) {
        userValidator.validate(userForm, bindingResult);
        if (bindingResult.hasErrors()) {
            return "registration";
        }
        String rawPassword = userForm.getPassword();
        userService.register(userForm);
        securityService.autologin(userForm.getUsername(), rawPassword, request, response);
        return "redirect:/welcome?joined";
    }

    /** Course demo: every user, each linking to /users/{id}. */
    @GetMapping("/users")
    public String getAllUsers(final Model model) {
        List<User> users = userService.getList();
        model.addAttribute("users", users.stream().map(UserSummary::of).toList());
        model.addAttribute("emails", users.stream().map(User::getUserEmail).toList());
        return "userList";
    }

    /** Course demo: first visit reads MySQL and fills Memcached, later visits read the cache. */
    @GetMapping("/users/{id}")
    public String getOneUser(@PathVariable("id") final long id, final Model model) {
        ProfileService.Lookup lookup = profileService.get(id);
        if (lookup == null) {
            throw new UserNotFoundException("No user with id " + id);
        }
        model.addAttribute("user", lookup.getProfile());
        model.addAttribute("Result", lookup.getSource());
        model.addAttribute("fromCache", lookup.isFromCache());
        return "user";
    }
}
