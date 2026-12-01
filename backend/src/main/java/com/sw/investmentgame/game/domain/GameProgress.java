package com.sw.investmentgame.game.domain;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.sw.investmentgame.game.domain.GameProgress.PricePoint;
import com.sw.investmentgame.game.domain.GameProgress.Trade;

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
        List<AugmentOption> pendingAugments,
        List<ActiveAugment> activeAugments,
        int newsTriggerCount,
        EventChainProgress eventChain,
        int dantaUsesMonth, DantaSession dantaSession, MonthlySettlement.Book settlementBook, List<QuestProgress> quests) {

    public static final int SCHEMA_VERSION = 1;
    public static final int TOTAL_MONTHS = 12;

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
        List<MonthlyPerformance> performanceHistory,
        MarketEvent marketEvent,
        List<OccurredEvent> eventHistory,
        List<AugmentOption> pendingAugments,
        List<ActiveAugment> activeAugments,
        int newsTriggerCount,
        EventChainProgress eventChain) {
        this(schemaVersion, currentMonth, totalMonths, initialCash, cash, status, assets, positions, histories, trades, performanceHistory, marketEvent, eventHistory, pendingAugments, activeAugments, newsTriggerCount, eventChain, 0, null, null);
    }

    public GameProgress(int schemaVersion, int currentMonth, int totalMonths, long initialCash, long cash,
            GameStatus status, List<Asset> assets, Map<String, Position> positions,
            Map<String, List<PricePoint>> histories, List<Trade> trades, List<MonthlyPerformance> performanceHistory,
            MarketEvent marketEvent, List<OccurredEvent> eventHistory, int dantaUsesMonth, DantaSession dantaSession,
            List<AugmentOption> pendingAugments, List<ActiveAugment> activeAugments, int newsTriggerCount) {
        this(schemaVersion, currentMonth, totalMonths, initialCash, cash, status, assets, positions, histories, trades,
                performanceHistory, marketEvent, eventHistory,
                pendingAugments, activeAugments, newsTriggerCount, EventChainProgress.empty(), dantaUsesMonth, dantaSession, null);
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
        List<MonthlyPerformance> performanceHistory,
        MarketEvent marketEvent,
        List<OccurredEvent> eventHistory,
        List<AugmentOption> pendingAugments,
        List<ActiveAugment> activeAugments,
        int newsTriggerCount,
        EventChainProgress eventChain,
        int dantaUsesMonth, DantaSession dantaSession, MonthlySettlement.Book settlementBook) {
        this(schemaVersion, currentMonth, totalMonths, initialCash, cash, status, assets, positions, histories, trades,
                performanceHistory, marketEvent, eventHistory, pendingAugments, activeAugments, newsTriggerCount,
                eventChain, dantaUsesMonth, dantaSession, settlementBook, List.of());
    }

    public GameProgress withQuests(List<QuestProgress> nextQuests) {
        return new GameProgress(schemaVersion, currentMonth, totalMonths, initialCash, cash, status,
                assets, positions, histories, trades, performanceHistory, marketEvent, eventHistory,
                pendingAugments, activeAugments, newsTriggerCount, eventChain, dantaUsesMonth, dantaSession,
                settlementBook, nextQuests);
    }

    public GameProgress withSettlementBook(MonthlySettlement.Book book) {
        return new GameProgress(schemaVersion, currentMonth, totalMonths, initialCash, cash, status,
                assets, positions, histories, trades, performanceHistory, marketEvent, eventHistory,
                pendingAugments, activeAugments, newsTriggerCount, eventChain, dantaUsesMonth, dantaSession, book, quests);
    }

    public GameProgress {
        quests = quests == null ? List.of() : List.copyOf(quests);
        assets = List.copyOf(assets);
        positions = Map.copyOf(positions);
        Map<String, List<PricePoint>> historyCopy = new LinkedHashMap<>();
        histories.forEach((id, points) -> historyCopy.put(id, List.copyOf(points)));
        histories = Map.copyOf(historyCopy);
        trades = List.copyOf(trades);
        performanceHistory = performanceHistory == null ? List.of() : List.copyOf(performanceHistory);
        marketEvent = marketEvent == null ? MarketEvent.initial() : marketEvent;
        eventHistory = eventHistory == null ? List.of() : List.copyOf(eventHistory);
        pendingAugments = pendingAugments == null ? List.of() : List.copyOf(pendingAugments);
        activeAugments = activeAugments == null ? List.of() : List.copyOf(activeAugments);
        newsTriggerCount = Math.max(0, newsTriggerCount);
        eventChain = eventChain == null ? EventChainProgress.empty() : eventChain;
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
                List.of(), MarketEvent.initial(), List.of(), List.of(), List.of(), 0);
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
                performanceHistory, MarketEvent.initial(), List.of(), List.of(), List.of(), 0);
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
            List<MonthlyPerformance> performanceHistory,
            MarketEvent marketEvent,
            List<OccurredEvent> eventHistory) {
        this(schemaVersion, currentMonth, totalMonths, initialCash, cash, status, assets, positions, histories, trades,
                performanceHistory, marketEvent, eventHistory, List.of(), List.of(), 0);
    }

    // Schema-v1 compatibility. The old counter cannot identify any actual news.
    public GameProgress(int schemaVersion, int currentMonth, int totalMonths, long initialCash, long cash,
            GameStatus status, List<Asset> assets, Map<String, Position> positions,
            Map<String, List<PricePoint>> histories, List<Trade> trades,
            List<MonthlyPerformance> performanceHistory, MarketEvent marketEvent, List<OccurredEvent> eventHistory,
            List<AugmentOption> pendingAugments, List<ActiveAugment> activeAugments, int newsTriggerCount) {
        this(schemaVersion, currentMonth, totalMonths, initialCash, cash, status, assets, positions, histories,
                trades, performanceHistory, marketEvent, eventHistory, pendingAugments, activeAugments,
                newsTriggerCount, EventChainProgress.empty());
    }

    public GameProgress withTurnState(long nextCash, List<AugmentOption> pending, List<ActiveAugment> active,
            EventChainProgress chain) {
        return new GameProgress(schemaVersion, currentMonth, totalMonths, initialCash, nextCash, status,
                assets, positions, histories, trades, performanceHistory, marketEvent, eventHistory,
                pending, active, newsTriggerCount, chain, dantaUsesMonth, dantaSession, settlementBook, quests);
    }

    public GameProgress withTrade(long nextCash, Map<String, Position> nextPositions, List<Trade> nextTrades) {
        return new GameProgress(schemaVersion, currentMonth, totalMonths, initialCash, nextCash, status,
                assets, nextPositions, histories, nextTrades, performanceHistory, marketEvent, eventHistory,
                pendingAugments, activeAugments, newsTriggerCount, eventChain, dantaUsesMonth, dantaSession, settlementBook, quests);
    }

    public GameProgress withSelectedNormalEvent(MarketEventCatalog.EventDefinition event) {
        var selected = new java.util.ArrayList<>(eventHistory);
        selected.add(OccurredEvent.from(currentMonth, event));
        return new GameProgress(schemaVersion, currentMonth, totalMonths, initialCash, cash, status,
                assets, positions, histories, trades, performanceHistory, MarketEvent.from(currentMonth, event), selected,
                pendingAugments, activeAugments, newsTriggerCount, eventChain, dantaUsesMonth, dantaSession, settlementBook, quests);
    }

    public GameProgress withMonthlySnapshot(int month, List<Asset> nextAssets,
            Map<String, List<PricePoint>> nextHistories, MarketEvent nextEvent, List<OccurredEvent> nextEvents) {
        return new GameProgress(schemaVersion, month, totalMonths, initialCash, cash,
                month == TOTAL_MONTHS ? GameStatus.FINISHED : GameStatus.PLAYING,
                nextAssets, positions, nextHistories, trades, performanceHistory, nextEvent, nextEvents,
                pendingAugments, activeAugments, newsTriggerCount, eventChain, 0, null, settlementBook, quests);
    }

    public GameProgress withPerformanceHistory(List<MonthlyPerformance> performance) {
        return new GameProgress(schemaVersion, currentMonth, totalMonths, initialCash, cash, status,
                assets, positions, histories, trades, performance, marketEvent, eventHistory,
                pendingAugments, activeAugments, newsTriggerCount, eventChain, dantaUsesMonth, dantaSession, settlementBook, quests);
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
        GameProgress initial = new GameProgress(SCHEMA_VERSION, game.getCurrentMonth(), TOTAL_MONTHS,
                Game.INITIAL_CASH, game.getCash(), game.getStatus(), assets, Map.of(), histories, List.of(),
                List.of(), MarketEvent.initial(), List.of(), List.of(), List.of(), 0);
        MonthlyPerformance firstMonth = MonthlyPerformance.from(game.getCurrentMonth(), Portfolio.evaluate(initial));
        return MonthlySettlement.initialize(initial.withPerformanceHistory(List.of(firstMonth)));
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

    public record Position(int quantity, @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal averagePrice) {
    }

    public record PricePoint(int month, long price) {
    }

    public record DantaSession(String assetId, long initialCash, long cash, int unitQuantity, int shares) {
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
                    "1,000만 원으로 투자를 시작하세요. 2월부터 일반 이벤트 3개 중 하나를 선택합니다.",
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
}
