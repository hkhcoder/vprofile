package com.visualpathit.account.service;

import java.util.List;

import com.visualpathit.account.model.User;

public interface UserService {

    /** Saves a new user: hashes the password and gives the user ROLE_USER. */
    void register(User user);

    /** Saves changes to an existing user. The password hash is left alone. */
    void update(User user);

    User findByUsername(String username);

    User findById(long id);

    List<User> getList();
}
