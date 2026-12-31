package com.cbchp.golden.web;

/** Request is structurally invalid. Messages must never contain member data. */
public class BadRequestException extends RuntimeException {

    public BadRequestException(String message) {
        super(message);
    }
}
