package com.sw.investmentgame.game.api;

import com.sw.investmentgame.game.application.GameException;
import com.sw.investmentgame.game.domain.TradeException;
import com.sw.investmentgame.game.domain.MonthException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import jakarta.servlet.http.HttpServletRequest;

@RestControllerAdvice(basePackageClasses = GameController.class)
@Profile("db")
public class GameExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GameExceptionHandler.class);

    @ExceptionHandler(GameException.class)
    public ResponseEntity<ErrorResponse> handleGameException(GameException exception) {
        HttpStatus status = switch (exception.getReason()) {
            case GAME_NOT_FOUND, SETTLEMENT_NOT_FOUND -> HttpStatus.NOT_FOUND;
            case GAME_ACCESS_DENIED -> HttpStatus.FORBIDDEN;
            case ASSET_CATALOG_UNAVAILABLE -> HttpStatus.SERVICE_UNAVAILABLE;
            case GAME_STATE_INVALID -> HttpStatus.INTERNAL_SERVER_ERROR;
            case INVALID_NICKNAME -> HttpStatus.BAD_REQUEST;
            case GAME_NOT_FINISHED, RESULT_ALREADY_SUBMITTED, SETTLEMENT_PENDING -> HttpStatus.CONFLICT;
            case RESULT_OUT_OF_RANGE -> HttpStatus.UNPROCESSABLE_ENTITY;
        };
        return ResponseEntity.status(status)
                .body(new ErrorResponse(exception.getReason().name(), exception.getMessage()));
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleInvalidId() {
        return ResponseEntity.badRequest()
                .body(new ErrorResponse("INVALID_GAME_ID", "게임 ID는 UUID 형식이어야 합니다."));
    }

    @ExceptionHandler(TradeException.class)
    public ResponseEntity<ErrorResponse> handleTradeException(TradeException exception) {
        HttpStatus status = switch (exception.getReason()) {
            case INVALID_TRADE, INVALID_TRADE_AMOUNT -> HttpStatus.BAD_REQUEST;
            case ASSET_NOT_FOUND -> HttpStatus.NOT_FOUND;
            case INSUFFICIENT_CASH, INSUFFICIENT_HOLDINGS, GAME_FINISHED, AUGMENT_REQUIRED -> HttpStatus.CONFLICT;
            case INVALID_GAME_STATE -> HttpStatus.INTERNAL_SERVER_ERROR;
        };
        return ResponseEntity.status(status)
                .body(new ErrorResponse(exception.getReason().name(), exception.getMessage()));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleInvalidBody(HttpServletRequest request) {
        if (request.getRequestURI().endsWith("/augments/select")) {
            return ResponseEntity.badRequest().body(new ErrorResponse("INVALID_AUGMENT", "월과 증강 ID를 담은 JSON 객체가 필요합니다."));
        }
        if (request.getRequestURI().endsWith("/result")) {
            return ResponseEntity.badRequest().body(new ErrorResponse("INVALID_NICKNAME", "닉네임을 담은 JSON 객체가 필요합니다."));
        }
        if (request.getRequestURI().endsWith("/months/next")) {
            return ResponseEntity.badRequest().body(new ErrorResponse("INVALID_MONTH", "월 진행 요청 JSON을 확인해 주세요."));
        }
        return ResponseEntity.badRequest().body(new ErrorResponse("INVALID_TRADE", "거래 요청 JSON을 확인해 주세요."));
    }

    @ExceptionHandler(MonthException.class)
    public ResponseEntity<ErrorResponse> handleMonthException(MonthException exception) {
        HttpStatus status = switch (exception.getReason()) {
            case INVALID_MONTH, INVALID_AUGMENT -> HttpStatus.BAD_REQUEST;
            case MONTH_MISMATCH, GAME_FINISHED, AUGMENT_REQUIRED -> HttpStatus.CONFLICT;
            case INVALID_GAME_STATE -> HttpStatus.INTERNAL_SERVER_ERROR;
            case INVALID_MARKET_RESPONSE -> HttpStatus.BAD_GATEWAY;
            case MARKET_ENGINE_UNAVAILABLE -> HttpStatus.SERVICE_UNAVAILABLE;
        };
        return ResponseEntity.status(status).body(new ErrorResponse(exception.getReason().name(), exception.getMessage()));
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
