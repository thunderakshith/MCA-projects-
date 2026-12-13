package com.smartpark.service;

import com.smartpark.model.User;
import com.smartpark.exception.InvalidUserException;

// Interface defining user-related operations
public interface UserService {
    boolean authenticate(User user, String inputUsername, String inputPassword) throws InvalidUserException;
}