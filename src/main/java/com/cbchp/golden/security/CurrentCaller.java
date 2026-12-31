package com.cbchp.golden.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/** Access to the authenticated caller for controllers. */
public final class CurrentCaller {

    private CurrentCaller() {
    }

    public static CallerContext get() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof CallerContext caller)) {
            throw new IllegalStateException("No authenticated caller");
        }
        return caller;
    }
}
