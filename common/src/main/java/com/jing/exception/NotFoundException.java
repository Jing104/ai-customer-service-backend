package com.jing.exception;

/**
 * XXX未发现导致的异常
 */
public class NotFoundException extends RuntimeException{
    public NotFoundException(String message) {
        super(message);
    }
}
