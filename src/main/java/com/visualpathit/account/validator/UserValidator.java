package com.visualpathit.account.validator;

import java.util.regex.Pattern;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.validation.Errors;
import org.springframework.validation.ValidationUtils;
import org.springframework.validation.Validator;

import com.visualpathit.account.model.User;
import com.visualpathit.account.service.UserService;

/** Checks the registration form. Messages live in validation.properties. */
@Component
public class UserValidator implements Validator {

    private static final Pattern USERNAME = Pattern.compile("[A-Za-z0-9._-]+");

    @Autowired
    private UserService userService;

    @Override
    public boolean supports(final Class<?> aClass) {
        return User.class.equals(aClass);
    }

    @Override
    public void validate(final Object o, final Errors errors) {
        User user = (User) o;
        String username = user.getUsername() == null ? "" : user.getUsername().trim();
        user.setUsername(username);

        ValidationUtils.rejectIfEmptyOrWhitespace(errors, "username", "NotEmpty");
        if (username.length() < 6 || username.length() > 32) {
            errors.rejectValue("username", "Size.userForm.username");
        } else if (!USERNAME.matcher(username).matches()) {
            errors.rejectValue("username", "Pattern.userForm.username");
        } else if (userService.findByUsername(username) != null) {
            errors.rejectValue("username", "Duplicate.userForm.username");
        }

        if (user.getUserEmail() != null && !user.getUserEmail().isBlank()
                && !ProfileValidator.isEmail(user.getUserEmail().trim())) {
            errors.rejectValue("userEmail", "Email.userForm.userEmail");
        }
        if (user.getDisplayName() != null && user.getDisplayName().trim().length() > ProfileValidator.MAX_NAME) {
            errors.rejectValue("displayName", "Size.userForm.displayName");
        }

        String password = user.getPassword() == null ? "" : user.getPassword();
        ValidationUtils.rejectIfEmptyOrWhitespace(errors, "password", "NotEmpty");
        if (password.length() < 8 || password.length() > 32) {
            errors.rejectValue("password", "Size.userForm.password");
        }

        if (user.getPasswordConfirm() == null || !user.getPasswordConfirm().equals(password)) {
            errors.rejectValue("passwordConfirm", "Diff.userForm.passwordConfirm");
        }
    }
}
