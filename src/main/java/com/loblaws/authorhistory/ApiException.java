package com.loblaws.authorhistory;

/** Thrown when the upstream API cannot be reached or returns an unusable response. */
public class ApiException extends RuntimeException {

    public ApiException(String message) {
        super(message);
    }

    public ApiException(String message, Throwable cause) {
        super(message, cause);
    }
}
