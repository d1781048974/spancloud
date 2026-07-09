package com.clouddrive.cloudspan.service;

import com.clouddrive.cloudspan.entity.User;

public interface UserService {

    User register(String username, String password, String email);

    User findByUsername(String username);

    boolean checkPassword(String rawPassword, String encodedPassword);

    User getById(Long id);
}