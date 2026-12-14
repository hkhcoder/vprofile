package com.visualpathit.account.validatorTest;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

import com.visualpathit.account.model.User;
import com.visualpathit.account.validator.ProfileValidator;

class ProfileValidatorTest {

    @Test
    void sensibleProfileIsFine() {
        User u = new User();
        u.setDisplayName("Priya Sharma");
        u.setUserEmail("priya@example.com");
        u.setBio("DevOps engineer. Coffee in, pipelines out.");
        assertNull(ProfileValidator.check(u));
    }

    @Test
    void badEmailAndLongBioAreCaught() {
        User u = new User();
        u.setUserEmail("not-an-email");
        assertNotNull(ProfileValidator.check(u));
        User v = new User();
        v.setBio("x".repeat(ProfileValidator.MAX_BIO + 1));
        assertNotNull(ProfileValidator.check(v));
    }
}
