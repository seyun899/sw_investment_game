package com.sw.investmentgame.game.domain;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.sw.investmentgame.game.application.QuestService;
import com.sw.investmentgame.game.domain.GameProgress.MarketEvent;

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
        List<Trade> trades,
        List<MonthlyPerformance> performanceHistory,
        MarketEvent marketEvent,
        List<OccurredEvent> eventHistory,

        // 목표(퀘스트 추가)
        List<QuestProgress> quests
    ) {

    public static final int SCHEMA_VERSION = 1;
    public static final int TOTAL_MONTHS = 12;

    public GameProgress {
        assets = List.copyOf(assets);
        positions = Map.copyOf(positions);
        Map<String, List<PricePoint>> historyCopy = new LinkedHashMap<>();
        histories.forEach((id, points) -> historyCopy.put(id, List.copyOf(points)));
        histories = Map.copyOf(historyCopy);
        trades = List.copyOf(trades);
        performanceHistory = performanceHistory == null ? List.of() : List.copyOf(performanceHistory);
        marketEvent = marketEvent == null ? MarketEvent.initial() : marketEvent;
        eventHistory = eventHistory == null ? List.of() : List.copyOf(eventHistory);

        // 목표(퀘스트 추가)
        quests = quests == null ? List.of() : List.copyOf(quests);
    }

    public GameProgress(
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
        this(schemaVersion, currentMonth, totalMonths, initialCash, cash, status, assets, positions, histories, trades,
                List.of(), MarketEvent.initial(), List.of(), 
                
                // quests 필드가 추가되어 기본값을 전달
                List.of());
    }

    public GameProgress(
            int schemaVersion,
            int currentMonth,
            int totalMonths,
            long initialCash,
            long cash,
            GameStatus status,
            List<Asset> assets,
            Map<String, Position> positions,
            Map<String, List<PricePoint>> histories,
            List<Trade> trades,
            List<MonthlyPerformance> performanceHistory) {
        this(schemaVersion, currentMonth, totalMonths, initialCash, cash, status, assets, positions, histories, trades,
                performanceHistory, MarketEvent.initial(), List.of(), 

                // quests 필드가 추가되어 기본값을 전달
                List.of());
    }

    public static GameProgress start(Game game, List<AssetCatalogItem> catalog, List<QuestProgress> quests) {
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
        GameProgress initial = new GameProgress(SCHEMA_VERSION, game.getCurrentMonth(), TOTAL_MONTHS,
                Game.INITIAL_CASH, game.getCash(), game.getStatus(), assets, Map.of(), histories, List.of(),
                List.of(), MarketEvent.initial(), List.of(),
                
                // quests 필드가 추가되어 값을 전달
                quests
            );
        MonthlyPerformance firstMonth = MonthlyPerformance.from(game.getCurrentMonth(), Portfolio.evaluate(initial));
        return new GameProgress(SCHEMA_VERSION, game.getCurrentMonth(), TOTAL_MONTHS,
                Game.INITIAL_CASH, game.getCash(), game.getStatus(), assets, Map.of(), histories, List.of(),
                List.of(firstMonth), MarketEvent.initial(), List.of(),
            
                // quests 필드가 추가되어 값을 전달
                quests
            );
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

    public record MonthlyPerformance(
            int month,
            long cash,
            BigDecimal holdingsValue,
            BigDecimal totalAssets,
            BigDecimal returnRate) {
        public static MonthlyPerformance from(int month, Portfolio portfolio) {
            return new MonthlyPerformance(
                    month,
                    portfolio.cash(),
                    portfolio.holdingsValue(),
                    portfolio.totalAssets(),
                    portfolio.returnRate());
        }
    }

    public record MarketEvent(
            String eventId,
            int grade,
            String title,
            String description,
            String countdown) {
        public static MarketEvent initial() {
            return new MarketEvent(
                    null,
                    0,
                    "갤럭시 시장 개장",
                    "1,000만 원으로 투자를 시작하세요. 월 진행 시 시장 이벤트와 주가가 갱신됩니다.",
                    "1개월");
        }

        public static MarketEvent from(int month, MarketEventCatalog.EventDefinition definition) {
            return new MarketEvent(
                    definition.id(),
                    definition.grade(),
                    definition.title(),
                    definition.description(),
                    month + "개월");
        }
    }

    public record EventEffect(String category, BigDecimal rate) {
    }

    public record OccurredEvent(
            int month,
            String eventId,
            int grade,
            String title,
            String description,
            List<EventEffect> effects) {
        public OccurredEvent {
            effects = effects == null ? List.of() : List.copyOf(effects);
        }

        public static OccurredEvent from(int month, MarketEventCatalog.EventDefinition definition) {
            List<EventEffect> mappedEffects = definition.effects().stream()
                    .map(effect -> new EventEffect(effect.category(), effect.rate()))
                    .toList();
            return new OccurredEvent(
                    month,
                    definition.id(),
                    definition.grade(),
                    definition.title(),
                    definition.description(),
                    mappedEffects);
        }
    }

    // quests필드 하나의 값만 변경하는 것이므로 따로 메서드로 분리
    public GameProgress withQuests(List<QuestProgress> quests) {
        return new GameProgress(
            schemaVersion,
            currentMonth,
            totalMonths,
            initialCash,
            cash,
            status,
            assets,
            positions,
            histories,
            trades,
            performanceHistory,
            marketEvent,
            eventHistory,
            quests
        );
    }
}