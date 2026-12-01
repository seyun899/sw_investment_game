package com.sw.investmentgame.common.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

@Component
public class CurrentUser {

    public Integer getUserId() {
        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || !authentication.isAuthenticated()) {
            return null;
        }

        if (!(authentication instanceof JwtAuthenticationToken jwtAuthentication)) {
            return null;
        }

        return Integer.valueOf(jwtAuthentication.getToken().getSubject());
    }
}
