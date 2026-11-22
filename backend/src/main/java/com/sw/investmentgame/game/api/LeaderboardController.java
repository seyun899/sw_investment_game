package com.sw.investmentgame.game.api;

import java.util.List;

import com.sw.investmentgame.game.application.GameService;
import com.sw.investmentgame.game.domain.LeaderboardEntry;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("db")
@RequestMapping("/api/leaderboard")
public class LeaderboardController {

    private final GameService gameService;

    public LeaderboardController(GameService gameService) {
        this.gameService = gameService;
    }

    @GetMapping
    public List<LeaderboardEntry> getLeaderboard() {
        return gameService.getLeaderboard();
    }
}