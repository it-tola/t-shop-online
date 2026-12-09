package com.it_tola.tola_store.exception;

import org.springframework.http.HttpStatus;

public class TooManyAttemptsException extends BaseException {
    public TooManyAttemptsException(String message) {
        super(HttpStatus.TOO_MANY_REQUESTS, message);
    }
}