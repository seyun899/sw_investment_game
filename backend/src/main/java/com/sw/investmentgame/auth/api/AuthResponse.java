package com.sw.investmentgame.auth.api;

public record AuthResponse(
        String accessToken,
        String tokenType,
        long expiresIn,
        Integer userId,
        String username,
        String playerName
) {
    
}