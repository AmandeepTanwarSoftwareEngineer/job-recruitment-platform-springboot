package com.achal.jobportal.security;

import com.achal.jobportal.exception.UnauthorizedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

@Component
public class CurrentUserProvider {

    // The token's claims are set by JwtService in the auth service:
    // "sub" = user id, plus "name", "email" and "role".
    public CurrentUser getCurrentUser() {
        Jwt jwt = currentJwt();
        return new CurrentUser(
                Long.valueOf(jwt.getSubject()),
                jwt.getClaimAsString("name"),
                jwt.getClaimAsString("email"),
                jwt.getClaimAsString("role"));
    }

    // The raw token, so one service can call another as the same user.
    public String getCurrentToken() {
        return currentJwt().getTokenValue();
    }

    private static Jwt currentJwt() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication instanceof JwtAuthenticationToken token) {
            return token.getToken();
        }
        throw new UnauthorizedException("You are not signed in");
    }
}
