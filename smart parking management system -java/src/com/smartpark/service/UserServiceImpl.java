package com.smartpark.service;

import com.smartpark.model.User;
import com.smartpark.exception.InvalidUserException;

public class UserServiceImpl implements UserService {

    @Override
    public boolean authenticate(User user, String inputUsername, String inputPassword) throws InvalidUserException {

        if (!user.isValid()) {
            throw new InvalidUserException("Stored user data is invalid (username/password too short).");
        }

        if (inputUsername == null || inputPassword == null) {
            throw new InvalidUserException("Username or password cannot be empty.");
        }

        return user.getUsername().equals(inputUsername) && user.getPassword().equals(inputPassword);
    }
}