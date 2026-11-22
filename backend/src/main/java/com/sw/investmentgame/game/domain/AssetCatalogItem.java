package com.sw.investmentgame.game.domain;

import java.math.BigDecimal;

public record AssetCatalogItem(int id, String symbol, String name, String category, long initialPrice,
        BigDecimal minChangeRate, BigDecimal maxChangeRate) {
    public AssetCatalogItem(int id, String symbol, String name, String category, long initialPrice) {
        this(id, symbol, name, category, initialPrice, BigDecimal.ZERO, BigDecimal.ZERO);
    }
}
