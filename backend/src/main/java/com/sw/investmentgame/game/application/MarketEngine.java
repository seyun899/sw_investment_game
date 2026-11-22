package com.sw.investmentgame.game.application;

import java.util.List;
import java.util.Map;
import com.sw.investmentgame.game.domain.GameProgress;

public interface MarketEngine {
    Map<String, Long> calculate(long seed, int month, List<GameProgress.Asset> assets);
}
