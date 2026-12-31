package com.cbchp.golden.web;

/** Used both for missing records and for records the caller may not see, so the two are indistinguishable. */
public class NotFoundException extends RuntimeException {

    public NotFoundException(String message) {
        super(message);
    }
}
