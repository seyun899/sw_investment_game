package com.sw.investmentgame.game.api;

import com.sw.investmentgame.game.application.GameException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice(basePackageClasses = GameController.class)
@Profile("db")
public class GameExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GameExceptionHandler.class);

    @ExceptionHandler(GameException.class)
    public ResponseEntity<ErrorResponse> handleGameException(GameException exception) {
        HttpStatus status = switch (exception.getReason()) {
            case GAME_NOT_FOUND -> HttpStatus.NOT_FOUND;
            case ASSET_CATALOG_UNAVAILABLE -> HttpStatus.SERVICE_UNAVAILABLE;
            case GAME_STATE_INVALID -> HttpStatus.INTERNAL_SERVER_ERROR;
        };
        return ResponseEntity.status(status)
                .body(new ErrorResponse(exception.getReason().name(), exception.getMessage()));
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleInvalidId() {
        return ResponseEntity.badRequest()
                .body(new ErrorResponse("INVALID_GAME_ID", "게임 ID는 UUID 형식이어야 합니다."));
    }

    @ExceptionHandler({DataAccessException.class, CannotCreateTransactionException.class})
    public ResponseEntity<ErrorResponse> handleDatabaseFailure(RuntimeException exception) {
        log.error("게임 저장소 접근 실패", exception);
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(new ErrorResponse("DATABASE_UNAVAILABLE", "게임 저장소를 사용할 수 없습니다."));
    }

    public record ErrorResponse(String code, String message) {
    }
}
