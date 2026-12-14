package com.visualpathit.account.controllerTest;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.visualpathit.account.GlobalExceptionHandler;
import com.visualpathit.account.controller.UserController;
import com.visualpathit.account.service.ProfileService;
import com.visualpathit.account.service.SecurityService;
import com.visualpathit.account.service.UserService;
import com.visualpathit.account.setup.StandaloneMvcTestViewResolver;

public class UserControllerTest {

    @Mock
    private UserService userService;

    @Mock
    private SecurityService securityService;

    @Mock
    private ProfileService profileService;

    @InjectMocks
    private UserController controller;

    private MockMvc mockMvc;

    @BeforeEach
    public void setup() {
        MockitoAnnotations.openMocks(this);
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .setViewResolvers(new StandaloneMvcTestViewResolver()).build();
    }

    @Test
    public void registrationPageIsShownToVisitors() throws Exception {
        mockMvc.perform(get("/registration"))
                .andExpect(status().isOk())
                .andExpect(view().name("registration"))
                .andExpect(model().attributeExists("userForm"));
    }

    @Test
    public void loggedInUsersSkipRegistration() throws Exception {
        when(securityService.findLoggedInUsername()).thenReturn("admin_vp");
        mockMvc.perform(get("/registration"))
                .andExpect(redirectedUrl("/welcome"));
    }

    @Test
    public void loginPageIsShown() throws Exception {
        mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(view().name("login"));
    }

    @Test
    public void badLoginShowsAFriendlyMessage() throws Exception {
        mockMvc.perform(get("/login").param("error", ""))
                .andExpect(status().isOk())
                .andExpect(view().name("login"))
                .andExpect(model().attribute("error", "Invalid username or password."));
    }

    @Test
    public void logoutShowsAMessage() throws Exception {
        mockMvc.perform(get("/login").param("logout", ""))
                .andExpect(model().attribute("message", "You have been logged out."));
    }

    @Test
    public void rootRedirectsToTheFeed() throws Exception {
        mockMvc.perform(get("/")).andExpect(redirectedUrl("/welcome"));
        mockMvc.perform(get("/index")).andExpect(redirectedUrl("/welcome"));
    }

    @Test
    public void unknownUserGives404() throws Exception {
        when(profileService.get(999L)).thenReturn(null);
        mockMvc.perform(get("/users/999"))
                .andExpect(status().isNotFound())
                .andExpect(view().name("error/404"));
    }
}
