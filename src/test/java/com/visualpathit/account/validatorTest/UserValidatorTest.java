package com.visualpathit.account.validatorTest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.Errors;

import com.visualpathit.account.model.User;
import com.visualpathit.account.service.UserService;
import com.visualpathit.account.validator.UserValidator;

@ExtendWith(MockitoExtension.class)
class UserValidatorTest {

    @Mock
    private UserService userService;

    @InjectMocks
    private UserValidator validator;

    private static User user(String username, String password, String confirm) {
        User user = new User();
        user.setUsername(username);
        user.setPassword(password);
        user.setPasswordConfirm(confirm);
        return user;
    }

    private Errors validate(User user) {
        Errors errors = new BeanPropertyBindingResult(user, "userForm");
        validator.validate(user, errors);
        return errors;
    }

    @Test
    void validUserHasNoErrors() {
        Errors errors = validate(user("devops_student", "Passw0rd!", "Passw0rd!"));
        assertFalse(errors.hasErrors());
    }

    @Test
    void shortUsernameIsRejected() {
        Errors errors = validate(user("abc", "Passw0rd!", "Passw0rd!"));
        assertEquals("Size.userForm.username", errors.getFieldError("username").getCode());
    }

    @Test
    void duplicateUsernameIsRejected() {
        when(userService.findByUsername("admin_vp")).thenReturn(new User());
        Errors errors = validate(user("admin_vp", "Passw0rd!", "Passw0rd!"));
        assertEquals("Duplicate.userForm.username", errors.getFieldError("username").getCode());
    }

    @Test
    void shortPasswordIsRejected() {
        Errors errors = validate(user("devops_student", "short", "short"));
        assertEquals("Size.userForm.password", errors.getFieldError("password").getCode());
    }

    @Test
    void mismatchedConfirmationIsRejected() {
        Errors errors = validate(user("devops_student", "Passw0rd!", "Different1!"));
        assertNotNull(errors.getFieldError("passwordConfirm"));
        assertEquals("Diff.userForm.passwordConfirm", errors.getFieldError("passwordConfirm").getCode());
    }

    @Test
    void usernameWithSpacesIsRejected() {
        Errors errors = validate(user("devops student", "Passw0rd!", "Passw0rd!"));
        assertEquals("Pattern.userForm.username", errors.getFieldError("username").getCode());
    }

    @Test
    void badEmailIsRejected() {
        User u = user("devops_student", "Passw0rd!", "Passw0rd!");
        u.setUserEmail("nope");
        assertEquals("Email.userForm.userEmail", validate(u).getFieldError("userEmail").getCode());
    }
}
