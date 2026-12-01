
package com.sw.investmentgame.auth.api;

import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.sw.investmentgame.auth.application.JwtService;
import com.sw.investmentgame.auth.application.UserService;
import com.sw.investmentgame.auth.persistence.UserEntity;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/auth")
@Profile("db")
public class AuthController {

    private final UserService userService;
    private final JwtService jwtService;

    public AuthController(
            UserService userService,
            JwtService jwtService) {
        this.userService = userService;
        this.jwtService = jwtService;
    }

    @PostMapping("/register")
    public AuthResponse register(@Valid @RequestBody RegisterRequest request) {

        UserEntity user = userService.register(
                request.username(),
                request.password(),
                request.playerName()
        );

        return createAuthResponse(user);
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {

        UserEntity user = userService.login(
                request.username(),
                request.password()
        );

        return createAuthResponse(user);
    }

    private AuthResponse createAuthResponse(UserEntity user) {

        String accessToken = jwtService.generateToken(
                user.getId(),
                user.getUsername()
        );

        return new AuthResponse(
                accessToken,
                "Bearer",
                jwtService.getExpiration(),
                user.getId(),
                user.getUsername(),
                user.getPlayerName()
        );
    }
}
