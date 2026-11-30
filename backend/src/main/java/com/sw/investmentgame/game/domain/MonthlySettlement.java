package com.sw.investmentgame.game.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.UUID;

/** Immutable accounting independent of the mutable monthly chart snapshots. */
public final class MonthlySettlement {
    private MonthlySettlement() {}

    public record AssetSnapshot(String assetId, String name, String category, long price, int quantity) {}
    public record Snapshot(int month, long cash, BigDecimal holdingsValue, BigDecimal totalAssets,
            int tradeCount, List<AssetSnapshot> assets, boolean partial) {}
    public record DantaResult(String assetId, String name, long initialCash, long returnedCash, long profit) {}
    public record CashEntry(String title, long amount) {}
    public record PositionChange(String assetId, String name, String category, int previousQuantity, int quantity,
            long previousPrice, long price, BigDecimal previousValue, BigDecimal value, BigDecimal valueChange) {}
    public record Report(String id, int fromMonth, int toMonth, boolean partial,
            long previousCash, long cash, BigDecimal previousHoldingsValue, BigDecimal holdingsValue,
            BigDecimal previousTotalAssets, BigDecimal totalAssets, BigDecimal totalChange, BigDecimal changeRate,
            BigDecimal stockProfit, BigDecimal realizedProfit, BigDecimal unrealizedChange,
            BigDecimal dantaProfit, BigDecimal cashChange, List<PositionChange> positions,
            List<DantaResult> dantaResults, List<CashEntry> cashEntries) {}
    public record Book(Snapshot baseline, BigDecimal realizedProfit, List<DantaResult> dantaResults,
            List<CashEntry> cashEntries, List<Report> reports, String acknowledgedReportId) {
        public Book {
            realizedProfit = realizedProfit == null ? BigDecimal.ZERO : realizedProfit;
            dantaResults = dantaResults == null ? List.of() : List.copyOf(dantaResults);
            cashEntries = cashEntries == null ? List.of() : List.copyOf(cashEntries);
            reports = reports == null ? List.of() : List.copyOf(reports);
        }
    }

    public static GameProgress initialize(GameProgress state) {
        return state.withSettlementBook(new Book(snapshot(state, false), BigDecimal.ZERO,
                List.of(), List.of(), List.of(), null));
    }

    public static GameProgress ensure(GameProgress state) {
        if (state.settlementBook() != null) return state;
        // Earlier games have no immutable baseline or day-trading ledger. Start tracking now.
        var baseline = snapshot(state, true);
        if (state.dantaSession() != null) {
            long initialCash = state.dantaSession().initialCash();
            baseline = new Snapshot(baseline.month(), Math.addExact(baseline.cash(), initialCash),
                    baseline.holdingsValue(), baseline.totalAssets().add(BigDecimal.valueOf(initialCash)),
                    baseline.tradeCount(), baseline.assets(), true);
        }
        return state.withSettlementBook(new Book(baseline, BigDecimal.ZERO,
                List.of(), List.of(), List.of(), null));
    }

    private static Snapshot snapshot(GameProgress state, boolean partial) {
        var portfolio = Portfolio.evaluate(state);
        var assets = state.assets().stream().map(asset -> new AssetSnapshot(asset.id(), asset.name(),
                asset.category(), asset.price(), state.positions().containsKey(asset.id())
                        ? state.positions().get(asset.id()).quantity() : 0)).toList();
        return new Snapshot(state.currentMonth(), state.cash(), portfolio.holdingsValue(),
                portfolio.totalAssets(), state.trades().size(), assets, partial);
    }

    public static Report pending(GameProgress state) {
        var book = state.settlementBook();
        if (book == null || book.reports().isEmpty()) return null;
        var report = book.reports().getLast();
        return report.id().equals(book.acknowledgedReportId()) ? null : report;
    }

    public static GameProgress acknowledge(GameProgress state, String id) {
        var book = state.settlementBook();
        if (book == null || book.reports().stream().noneMatch(report -> report.id().equals(id))) {
            throw new IllegalArgumentException("정산 내역을 찾을 수 없습니다.");
        }
        if (!book.reports().getLast().id().equals(id)) return state;
        return state.withSettlementBook(new Book(book.baseline(), book.realizedProfit(), book.dantaResults(),
                book.cashEntries(), book.reports(), id));
    }

    public static Book recordRealized(Book book, BigDecimal profit) {
        return new Book(book.baseline(), book.realizedProfit().add(profit), book.dantaResults(),
                book.cashEntries(), book.reports(), book.acknowledgedReportId());
    }

    public static Book recordDanta(Book book, DantaResult result) {
        var results = new ArrayList<>(book.dantaResults());
        results.add(result);
        return new Book(book.baseline(), book.realizedProfit(), results, book.cashEntries(),
                book.reports(), book.acknowledgedReportId());
    }

    public static GameProgress recordCash(GameProgress state, String title, long amount) {
        if (amount == 0) return state;
        var book = state.settlementBook();
        var entries = new ArrayList<>(book.cashEntries());
        entries.add(new CashEntry(title, amount));
        return state.withSettlementBook(new Book(book.baseline(), book.realizedProfit(), book.dantaResults(),
                entries, book.reports(), book.acknowledgedReportId()));
    }

    public static GameProgress closeMonth(GameProgress state) {
        var book = state.settlementBook();
        var before = book.baseline();
        var after = snapshot(state, false);
        BigDecimal totalChange = after.totalAssets().subtract(before.totalAssets());
        BigDecimal dantaProfit = book.dantaResults().stream().map(result -> BigDecimal.valueOf(result.profit()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal cashChange = book.cashEntries().stream().map(entry -> BigDecimal.valueOf(entry.amount()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal stockProfit = totalChange.subtract(dantaProfit).subtract(cashChange);
        var heldIds = new LinkedHashSet<String>();
        before.assets().stream().filter(asset -> asset.quantity() > 0).forEach(asset -> heldIds.add(asset.assetId()));
        after.assets().stream().filter(asset -> asset.quantity() > 0).forEach(asset -> heldIds.add(asset.assetId()));
        state.trades().stream().limit(Math.max(0, state.trades().size() - before.tradeCount()))
                .forEach(trade -> heldIds.add(trade.assetId()));
        var positions = new ArrayList<PositionChange>();
        for (String id : heldIds) {
            var old = before.assets().stream().filter(asset -> asset.assetId().equals(id)).findFirst().orElseThrow();
            var current = after.assets().stream().filter(asset -> asset.assetId().equals(id)).findFirst().orElseThrow();
            var oldValue = BigDecimal.valueOf(old.price()).multiply(BigDecimal.valueOf(old.quantity()));
            var value = BigDecimal.valueOf(current.price()).multiply(BigDecimal.valueOf(current.quantity()));
            positions.add(new PositionChange(id, current.name(), current.category(), old.quantity(), current.quantity(),
                    old.price(), current.price(), oldValue, value, value.subtract(oldValue)));
        }
        var rate = before.totalAssets().signum() == 0 ? BigDecimal.ZERO
                : totalChange.movePointRight(2).divide(before.totalAssets(), 2, RoundingMode.HALF_UP);
        var report = new Report(UUID.randomUUID().toString(), before.month(), state.currentMonth(), before.partial(),
                before.cash(), after.cash(), before.holdingsValue(), after.holdingsValue(),
                before.totalAssets(), after.totalAssets(), totalChange, rate, stockProfit, book.realizedProfit(),
                stockProfit.subtract(book.realizedProfit()), dantaProfit, cashChange,
                List.copyOf(positions), book.dantaResults(), book.cashEntries());
        var reports = new ArrayList<>(book.reports());
        reports.add(report);
        return state.withSettlementBook(new Book(after, BigDecimal.ZERO, List.of(), List.of(), reports,
                book.acknowledgedReportId()));
    }
}
