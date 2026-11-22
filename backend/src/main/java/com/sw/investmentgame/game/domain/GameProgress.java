package com.sw.investmentgame.game.domain;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.annotation.JsonFormat;

public record GameProgress(
        int schemaVersion,
        int currentMonth,
        int totalMonths,
        long initialCash,
        long cash,
        GameStatus status,
        List<Asset> assets,
        Map<String, Position> positions,
        Map<String, List<PricePoint>> histories,
        List<Trade> trades) {

    public static final int SCHEMA_VERSION = 1;
    public static final int TOTAL_MONTHS = 12;

    public GameProgress {
        assets = List.copyOf(assets);
        positions = Map.copyOf(positions);
        Map<String, List<PricePoint>> historyCopy = new LinkedHashMap<>();
        histories.forEach((id, points) -> historyCopy.put(id, List.copyOf(points)));
        histories = Map.copyOf(historyCopy);
        trades = List.copyOf(trades);
    }

    public static GameProgress start(Game game, List<AssetCatalogItem> catalog) {
        if (catalog.isEmpty()) {
            throw new IllegalArgumentException("종목 기본 데이터가 필요합니다.");
        }
        List<Asset> assets = catalog.stream().map(item -> {
            if (item.id() <= 0 || item.initialPrice() <= 0
                    || item.symbol() == null || item.symbol().isBlank()
                    || item.name() == null || item.name().isBlank()
                    || item.category() == null || item.category().isBlank()
                    || item.minChangeRate() == null || item.maxChangeRate() == null
                    || item.minChangeRate().compareTo(BigDecimal.valueOf(-100)) < 0
                    || item.maxChangeRate().compareTo(new BigDecimal("999.99")) > 0
                    || item.minChangeRate().compareTo(item.maxChangeRate()) > 0
                    || item.minChangeRate().stripTrailingZeros().scale() > 2
                    || item.maxChangeRate().stripTrailingZeros().scale() > 2) {
                throw new IllegalArgumentException("종목 기본 데이터가 올바르지 않습니다.");
            }
            return new Asset(Integer.toString(item.id()), item.symbol(), item.name(), item.category(),
                    item.initialPrice(), BigDecimal.ZERO, item.minChangeRate(), item.maxChangeRate());
        }).toList();
        Map<String, List<PricePoint>> histories = new LinkedHashMap<>();
        assets.forEach(asset -> histories.put(asset.id(),
                List.of(new PricePoint(Game.INITIAL_MONTH, asset.price()))));
        if (histories.size() != assets.size()) {
            throw new IllegalArgumentException("종목 ID는 중복될 수 없습니다.");
        }
        return new GameProgress(SCHEMA_VERSION, game.getCurrentMonth(), TOTAL_MONTHS,
                Game.INITIAL_CASH, game.getCash(), game.getStatus(), assets, Map.of(), histories, List.of());
    }

    public record Asset(String id, String symbol, String name, String category, long price,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal changeRate,
            BigDecimal minChangeRate, BigDecimal maxChangeRate) {
        public Asset {
            minChangeRate = minChangeRate == null ? BigDecimal.ZERO : minChangeRate;
            maxChangeRate = maxChangeRate == null ? BigDecimal.ZERO : maxChangeRate;
        }

        public Asset(String id, String symbol, String name, String category, long price, BigDecimal changeRate) {
            this(id, symbol, name, category, price, changeRate, BigDecimal.ZERO, BigDecimal.ZERO);
        }
    }

    // MySQL JSON numeric values may round fractions to double precision.
    public record Position(int quantity, @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal averagePrice) {
    }

    public record PricePoint(int month, long price) {
    }

    public record Trade(String id, int month, String assetId, String side, int quantity, long price, long totalAmount) {
    }
}
