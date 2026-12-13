package com.smartpark.exception;

// Custom exception thrown when user details fail validation
public class InvalidUserException extends Exception {

    public InvalidUserException(String message) {
        super(message);
    }
}