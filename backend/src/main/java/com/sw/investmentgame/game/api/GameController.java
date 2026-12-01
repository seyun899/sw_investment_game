package com.sw.investmentgame.game.api;

import java.net.URI;
import java.util.UUID;

import com.sw.investmentgame.game.application.GameService;
import com.sw.investmentgame.game.domain.GameResult;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("db")
@RequestMapping("/api/games")
public class GameController {

    private final GameService gameService;

    public GameController(GameService gameService) {
        this.gameService = gameService;
    }

    @PostMapping
    public ResponseEntity<GameResponse> create() {
        GameResponse response = GameResponse.from(gameService.create());
        return ResponseEntity.created(URI.create("/api/games/" + response.gameId())).body(response);
    }

    @GetMapping("/{gameId}")
    public GameResponse find(@PathVariable UUID gameId) {
        return GameResponse.from(gameService.find(gameId));
    }

    @PostMapping("/{gameId}/result")
    @ResponseStatus(HttpStatus.CREATED)
    public GameResult submitResult(@PathVariable UUID gameId, @RequestBody SubmitResultRequest request,
            java.security.Principal principal) {
        return gameService.submitResult(gameId, principal == null ? request.validatedNickname() : null);
    }

    @PostMapping("/{gameId}/trades")
    public GameResponse trade(@PathVariable UUID gameId, @RequestBody TradeRequest request) {
        return GameResponse.from(gameService.trade(gameId, request.assetId(), request.side(), request.validatedQuantity()));
    }

    @PostMapping("/{gameId}/augments/select")
    public GameResponse selectAugment(@PathVariable UUID gameId, @RequestBody AdvanceMonthRequest request) {
        return GameResponse.from(gameService.selectAugment(gameId, request.validatedMonth(), request.selectedAugmentId()));
    }

    @PostMapping("/{gameId}/months/next")
    public GameResponse advanceMonth(@PathVariable UUID gameId, @RequestBody AdvanceMonthRequest request) {
        return GameResponse.from(gameService.advanceMonth(gameId, request.validatedMonth(), request.selectedAugmentId()));
    }

    @PostMapping("/{gameId}/danta/start")
    public GameResponse startDanta(@PathVariable UUID gameId, @RequestBody DantaStartRequest request) {
        return GameResponse.from(gameService.startDanta(gameId, request.assetId(), request.validatedBudget(), request.validatedQuantity()));
    }

    @PostMapping("/{gameId}/danta/trades")
    public GameResponse tradeDanta(@PathVariable UUID gameId, @RequestBody DantaTradeRequest request) {
        return GameResponse.from(gameService.tradeDanta(gameId, request.side(), request.validatedPrice()));
    }

    @PostMapping("/{gameId}/danta/finish")
    public GameResponse finishDanta(@PathVariable UUID gameId, @RequestBody DantaTradeRequest request) {
        return GameResponse.from(gameService.finishDanta(gameId, request.validatedPrice()));
    }

    @PostMapping("/{gameId}/danta/cancel")
    public GameResponse cancelDanta(@PathVariable UUID gameId) {
        return GameResponse.from(gameService.cancelDanta(gameId));
    }

    @PostMapping("/{gameId}/settlements/{reportId}/ack")
    public GameResponse acknowledgeSettlement(@PathVariable UUID gameId, @PathVariable String reportId) {
        return GameResponse.from(gameService.acknowledgeSettlement(gameId, reportId));
    }
}
