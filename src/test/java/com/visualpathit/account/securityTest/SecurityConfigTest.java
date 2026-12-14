package com.visualpathit.account.securityTest;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.ImportResource;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

import com.visualpathit.account.model.Role;
import com.visualpathit.account.model.User;
import com.visualpathit.account.repository.UserRepository;

import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;

/**
 * Runs the real appconfig-security.xml: login required, Spring Security login/logout,
 * and CSRF protection. Only the database is replaced by a mock.
 */
@SpringJUnitWebConfig(SecurityConfigTest.Config.class)
class SecurityConfigTest {

    @Configuration
    @EnableWebMvc
    @ImportResource("file:src/main/webapp/WEB-INF/appconfig-security.xml")
    static class Config {

        @Bean
        UserRepository userRepository() {
            Role role = new Role();
            role.setName("ROLE_USER");
            User student = new User();
            student.setId(1L);
            student.setUsername("student01");
            student.setPassword(new BCryptPasswordEncoder(4).encode("Passw0rd!"));
            student.setRoles(Set.of(role));
            UserRepository repo = mock(UserRepository.class);
            when(repo.findByUsername("student01")).thenReturn(student);
            return repo;
        }

        @Bean
        Pages pages() {
            return new Pages();
        }
    }

    /** Stand-in pages, so only the security rules are tested here. */
    @Controller
    static class Pages {
        @GetMapping({"/welcome", "/login", "/registration", "/users"})
        @ResponseBody
        String page() {
            return "page";
        }

        @PostMapping("/posts")
        @ResponseBody
        String post() {
            return "posted";
        }
    }

    @Autowired
    private WebApplicationContext context;

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    @Test
    void visitorsAreSentToTheLoginPage() throws Exception {
        mvc.perform(get("/welcome")).andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/login"));
        mvc.perform(get("/users")).andExpect(redirectedUrl("/login"));
    }

    @Test
    void loginAndRegistrationAreOpen() throws Exception {
        mvc.perform(get("/login")).andExpect(status().isOk());
        mvc.perform(get("/registration")).andExpect(status().isOk());
    }

    @Test
    void correctPasswordLogsIn() throws Exception {
        mvc.perform(formLogin("/login").user("student01").password("Passw0rd!"))
                .andExpect(authenticated().withUsername("student01"))
                .andExpect(redirectedUrl("/welcome"));
    }

    @Test
    void wrongPasswordGoesBackToLoginWithError() throws Exception {
        mvc.perform(formLogin("/login").user("student01").password("wrong"))
                .andExpect(unauthenticated())
                .andExpect(redirectedUrl("/login?error"));
        mvc.perform(formLogin("/login").user("nobody").password("wrong"))
                .andExpect(unauthenticated())
                .andExpect(redirectedUrl("/login?error"));
    }

    @Test
    void formsWithoutCsrfTokenAreRefused() throws Exception {
        mvc.perform(post("/posts").with(user("student01"))).andExpect(status().isForbidden());
        mvc.perform(post("/posts").with(user("student01")).with(csrf())).andExpect(status().isOk());
    }

    @Test
    void logoutNeedsPostAndEndsTheSession() throws Exception {
        mvc.perform(post("/logout").with(user("student01")).with(csrf()))
                .andExpect(redirectedUrl("/login?logout"))
                .andExpect(unauthenticated());
    }
}
