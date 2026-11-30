package com.sw.investmentgame.auth.application;

import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sw.investmentgame.auth.persistence.UserEntity;
import com.sw.investmentgame.auth.persistence.UserPersistence;
import com.sw.investmentgame.common.exception.DuplicateUsernameException;
import com.sw.investmentgame.common.exception.InvalidCredentialsException;
import com.sw.investmentgame.common.exception.UserNotFoundException;

@Service
@Profile("db")
public class UserService {

    private final UserPersistence persistence;
    private final PasswordEncoder passwordEncoder;

    public UserService(
            UserPersistence persistence,
            PasswordEncoder passwordEncoder) {
        this.persistence = persistence;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public UserEntity register(
            String username,
            String rawPassword,
            String playerName) {

        if (persistence.existsByUsername(username)) {
            throw new DuplicateUsernameException("이미 사용 중인 아이디입니다.");
        }

        String passwordHash = passwordEncoder.encode(rawPassword);

        UserEntity user = new UserEntity(
                username,
                passwordHash,
                playerName
        );

        try {
            persistence.insert(user);
        } catch (org.springframework.dao.DataIntegrityViolationException exception) {
            if (exception.getMostSpecificCause() instanceof java.sql.SQLException sql && sql.getErrorCode() == 1062) {
                throw new DuplicateUsernameException("이미 사용 중인 아이디입니다.");
            }
            throw exception;
        }

        return user;
    }

    @Transactional(readOnly = true)
    public UserEntity login(String username, String rawPassword) {

        UserEntity user = persistence.findByUsername(username)
                .orElseThrow(() ->
                        new InvalidCredentialsException(
                                "아이디 또는 비밀번호가 올바르지 않습니다."
                        ));

        if (rawPassword.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72 || !passwordEncoder.matches(rawPassword, user.getPasswordHash())) {
            throw new InvalidCredentialsException(
                    "아이디 또는 비밀번호가 올바르지 않습니다."
            );
        }

        return user;
    }

    @Transactional(readOnly = true)
    public UserEntity findById(Integer userId) {
        return persistence.findById(userId)
                .orElseThrow(() ->
                        new UserNotFoundException("사용자를 찾을 수 없습니다."));
    }
}
