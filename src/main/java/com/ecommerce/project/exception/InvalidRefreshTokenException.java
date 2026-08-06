package com.ecommerce.project.exception;

public class InvalidRefreshTokenException extends RuntimeException{
    private static final long serialVersionUID = 1L;
    public InvalidRefreshTokenException(String message) {
        super(message);
    }
}
