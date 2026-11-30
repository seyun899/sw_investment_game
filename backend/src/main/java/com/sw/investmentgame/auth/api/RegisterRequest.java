package com.sw.investmentgame.auth.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterRequest(

        @NotBlank(message = "아이디를 입력해 주세요.")
        @Size(min = 4, max = 50, message = "아이디는 4~50자여야 합니다.")
        String username,

        @NotBlank(message = "비밀번호를 입력해 주세요.")
        @Size(min = 8, max = 72, message = "비밀번호는 8~72자여야 합니다.")
        String password,

        @NotBlank(message = "플레이어 이름을 입력해 주세요.")
        @Size(max = 50, message = "플레이어 이름은 최대 50자까지 가능합니다.")
        String playerName

) {
    @com.fasterxml.jackson.annotation.JsonIgnore
    @jakarta.validation.constraints.AssertTrue(message = "비밀번호는 UTF-8 기준 최대 72바이트여야 합니다.")
    public boolean isPasswordWithinLimit() {
        return password == null || password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length <= 72;
    }
}
