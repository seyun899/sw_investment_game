import com.sw.investmentgame.game.domain.*;
import com.sw.investmentgame.market.MarketCalculator;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/** Runs the real turn and price engines, without quest rewards, using all 48 seeded assets. */
public class QuestBalanceSimulation {
    static final int SAMPLES = 1000;
    static final GameTurn.PriceCalculator REAL = (seed, month, assets) -> MarketCalculator.calculate(
            new MarketCalculator.Input(1, seed, month, assets.stream().map(asset -> new MarketCalculator.Quote(
                    asset.id(), asset.price(), asset.minChangeRate(), asset.maxChangeRate())).toList())).prices();
    static final GameTurn.PriceCalculator FLAT = (seed, month, assets) -> assets.stream()
            .collect(Collectors.toMap(GameProgress.Asset::id, GameProgress.Asset::price));

    enum Strategy { CASH, HOLD, ROTATE }

    public static void main(String[] args) throws Exception {
        var catalog = catalog();
        if (catalog.size() != 48) throw new AssertionError("Expected the full 48-asset catalogue");
        var reports = new ArrayList<String>();
        reports.add(run(catalog, Strategy.ROTATE, REAL, true));
        reports.add(run(catalog, Strategy.ROTATE, REAL, false));
        reports.add(run(catalog, Strategy.ROTATE, FLAT, false));
        reports.add(run(catalog, Strategy.HOLD, REAL, false));
        reports.add(run(catalog, Strategy.CASH, REAL, false));
        String report = "{\n  \"samplesPerScenario\": " + SAMPLES + ",\n  \"turns\": 7,\n  \"questRewardsEnabled\": false,\n  \"scenarios\": [\n"
                + String.join(",\n", reports) + "\n  ]\n}\n";
        Path target = Path.of("backend/target/quest-balance.json");
        Files.createDirectories(target.getParent());
        Files.writeString(target, report);
        System.out.print(report);
    }

    static String run(List<AssetCatalogItem> catalog, Strategy strategy, GameTurn.PriceCalculator engine, boolean legacy) {
        var values = new ArrayList<Long>();
        var first15 = new ArrayList<Integer>();
        var first20 = new ArrayList<Integer>();
        for (long seed = 0; seed < SAMPLES; seed++) {
            final long gameSeed = seed;
            var state = GameProgress.start(new GameFactory(UUID::randomUUID, () -> gameSeed).create(), catalog);
            if (strategy != Strategy.CASH) state = invest(state, state.assets().stream().filter(asset -> !asset.category().equals("ETF")).toList());
            int hit15 = 0, hit20 = 0;
            for (int turn = 1; turn <= 7; turn++) {
                if (!state.pendingAugments().isEmpty()) {
                    var snapshot = state;
                    if (legacy) {
                        var choices = state.pendingAugments().stream().map(option -> {
                            var event = option.normalEvent();
                            return AugmentOption.fromNormalEvent(new MarketEventCatalog.EventDefinition(event.id(), event.grade(), event.title(), event.description(),
                                    event.effects().stream().map(effect -> new MarketEventCatalog.Effect(effect.category(),
                                            effect.rate().divide(new BigDecimal(effect.rate().signum() > 0 ? "2.5" : "1.5"), java.math.MathContext.DECIMAL128))).toList(), event.questEvent(), event.cashDelta()));
                        }).toList();
                        state = state.withTurnState(state.cash(), choices, state.activeAugments(), state.eventChain());
                    }
                    var chosen = state.pendingAugments().stream().max(Comparator.comparing(option -> score(snapshot, option.normalEvent(), strategy))).orElseThrow();
                    state = GameTurn.selectAugment(state, state.currentMonth(), chosen.id());
                    if (strategy == Strategy.ROTATE && !chosen.normalEvent().effects().isEmpty()) {
                        String category = chosen.normalEvent().effects().stream().max(Comparator.comparing(MarketEventCatalog.Effect::rate)).orElseThrow().category();
                        if (MarketEventCatalog.findCategoryRate(chosen.normalEvent(), category).signum() > 0) {
                            for (var entry : List.copyOf(state.positions().entrySet())) state = GameTrading.execute(state, entry.getKey(), "sell", entry.getValue().quantity());
                            state = invest(state, state.assets().stream().filter(asset -> normalize(asset.category()).equals(category)).toList());
                        }
                    }
                }
                state = GameTurn.advance(state, seed, state.currentMonth(), engine);
                long total = Portfolio.evaluate(state).totalAssets().longValueExact();
                if (total >= 15_000_000 && hit15 == 0) hit15 = turn;
                if (total >= 20_000_000 && hit20 == 0) hit20 = turn;
            }
            first15.add(hit15);
            first20.add(hit20);
            values.add(Portfolio.evaluate(state).totalAssets().longValueExact());
            if (!state.eventChain().completedQuestIds().isEmpty()) throw new AssertionError("Quest rewards skewed the balance");
        }
        values.sort(Long::compareTo);
        long mean = Math.round(values.stream().mapToLong(Long::longValue).average().orElseThrow());
        long median = values.get(SAMPLES / 2);
        if (strategy == Strategy.ROTATE && engine == REAL && !legacy && (median < 15_000_000 || median > 20_000_000)) {
            throw new AssertionError("Seven-turn median outside 15-20M: " + median);
        }
        return "    {\"strategy\": \"" + strategy + "\", \"engine\": \"" + (engine == REAL ? "production" : "flat")
                + "\", \"balance\": \"" + (legacy ? "previous" : "tuned") + "\", \"meanAssets\": " + mean + ", \"medianAssets\": " + median
                + ", \"p10Assets\": " + values.get(100) + ", \"p90Assets\": " + values.get(899)
                + ", \"reached15M\": " + first15.stream().filter(turn -> turn > 0).count()
                + ", \"medianFirst15MTurnAmongAchievers\": " + medianTurn(first15)
                + ", \"reached20M\": " + first20.stream().filter(turn -> turn > 0).count()
                + ", \"medianFirst20MTurnAmongAchievers\": " + medianTurn(first20) + "}";
    }

    static int medianTurn(List<Integer> turns) {
        var reached = turns.stream().filter(turn -> turn > 0).sorted().toList();
        return reached.isEmpty() ? 0 : reached.get(reached.size() / 2);
    }

    static BigDecimal score(GameProgress state, MarketEventCatalog.EventDefinition event, Strategy strategy) {
        if (strategy == Strategy.ROTATE) return event.effects().stream().map(MarketEventCatalog.Effect::rate).max(BigDecimal::compareTo).orElse(BigDecimal.ZERO);
        return state.assets().stream().map(asset -> BigDecimal.valueOf(asset.price())
                .multiply(BigDecimal.valueOf(state.positions().getOrDefault(asset.id(), new GameProgress.Position(0, BigDecimal.ZERO)).quantity()))
                .multiply(MarketEventCatalog.findCategoryRate(event, asset.category()))).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    static GameProgress invest(GameProgress state, List<GameProgress.Asset> assets) {
        long budget = state.cash() * 95 / 100 / assets.size();
        for (var asset : assets) {
            int quantity = (int) (budget / asset.price());
            if (quantity > 0) state = GameTrading.execute(state, asset.id(), "buy", quantity);
        }
        return state;
    }

    static String normalize(String category) { return "세계 교류".equals(category) ? "외계 교류" : category; }

    static List<AssetCatalogItem> catalog() throws Exception {
        String sql = Files.readString(Path.of("backend/src/main/resources/db/manual/seed-assets.sql")).replaceAll(" AS [a-z_]+", "");
        var matcher = Pattern.compile("SELECT '([^']+)', '([^']+)', '([^']+)', (\\d+), (-?[\\d.]+), (-?[\\d.]+)").matcher(sql);
        var assets = new ArrayList<AssetCatalogItem>();
        while (matcher.find()) assets.add(new AssetCatalogItem(assets.size() + 1, matcher.group(1), matcher.group(2), matcher.group(3),
                Long.parseLong(matcher.group(4)), new BigDecimal(matcher.group(5)), new BigDecimal(matcher.group(6))));
        return assets;
    }
}
