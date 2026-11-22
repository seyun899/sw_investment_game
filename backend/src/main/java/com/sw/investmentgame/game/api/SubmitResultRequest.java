package com.sw.investmentgame.game.api;

import java.util.regex.Pattern;

import com.fasterxml.jackson.databind.JsonNode;
import com.sw.investmentgame.game.application.GameException;

public record SubmitResultRequest(JsonNode nickname) {

    private static final Pattern EDGE_SPACES = Pattern.compile("^\\p{Zs}+|\\p{Zs}+$");
    private static final Pattern INVALID_CHARACTERS = Pattern.compile("[\\p{Cc}\\p{Cs}\\p{Zl}\\p{Zp}]");

    public String validatedNickname() {
        String name = nickname != null && nickname.isTextual()
                ? EDGE_SPACES.matcher(nickname.textValue()).replaceAll("") : "";
        if (name.isEmpty() || name.codePointCount(0, name.length()) > 50 || INVALID_CHARACTERS.matcher(name).find()) {
            throw new GameException(GameException.Reason.INVALID_NICKNAME, "닉네임은 줄바꿈과 제어 문자 없이 1~50자로 입력해 주세요.");
        }
        return name;
    }
}
