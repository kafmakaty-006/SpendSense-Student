package com.spendsense.security;

import com.spendsense.exception.UnauthorizedOperationException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * Utility for accessing authenticated student identity from server-side security context.
 *
 * Prevents client-side identity spoofing by never trusting userIds passed in requests.
 */
public final class SecurityUtils {

    private SecurityUtils() {
    }

    public static CustomUserDetails getAuthenticatedStudent() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || !(auth.getPrincipal() instanceof CustomUserDetails userDetails)) {
            throw new UnauthorizedOperationException("No authenticated student found in session.");
        }
        return userDetails;
    }

    public static Long getCurrentUserId() {
        return getAuthenticatedStudent().getId();
    }
}

