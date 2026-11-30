package com.sw.investmentgame.common.security;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CurrentUserTest {

    private CurrentUser currentUser;

    @BeforeEach
    void setUp() {
        currentUser = new CurrentUser();
        SecurityContextHolder.clearContext();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void getUserId_returnsUserId_whenJwtAuthenticationExists() {
        Jwt jwt = Jwt.withTokenValue("test-token")
                .header("alg", "none")
                .subject("2")
                .build();

        JwtAuthenticationToken authentication =
            new JwtAuthenticationToken(jwt, java.util.List.of());

        assertTrue(authentication.isAuthenticated());

        SecurityContextHolder.getContext()
                .setAuthentication(authentication);

        assertEquals(2, currentUser.getUserId());
    }

    @Test
    void getUserId_returnsNull_whenAuthenticationDoesNotExist() {
        assertNull(currentUser.getUserId());
    }

    @Test
    void getUserId_returnsNull_whenAuthenticationIsNotJwt() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("test", "password")
        );

        assertNull(currentUser.getUserId());
    }
}
