package com.sw.investmentgame.game.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class GameProgressTest {

    private final Game game = new GameFactory(UUID::randomUUID, () -> Long.MIN_VALUE).create();
    private final AssetCatalogItem asset = new AssetCatalogItem(1, "TEST", "테스트 종목", "기술", 10_000);

    @Test
    void createsVersionedSnapshotWithPricesAndEmptyPortfolio() {
        List<AssetCatalogItem> catalog = new ArrayList<>(List.of(asset));
        GameProgress progress = GameProgress.start(game, catalog, List.of());
        catalog.clear();

        assertThat(progress.schemaVersion()).isEqualTo(1);
        assertThat(progress.currentMonth()).isEqualTo(1);
        assertThat(progress.totalMonths()).isEqualTo(12);
        assertThat(progress.initialCash()).isEqualTo(10_000_000L);
        assertThat(progress.cash()).isEqualTo(10_000_000L);
        assertThat(progress.status()).isEqualTo(GameStatus.PLAYING);
        assertThat(progress.assets()).hasSize(1);
        assertThat(progress.assets().getFirst().id()).isEqualTo("1");
        assertThat(progress.assets().getFirst().price()).isEqualTo(10_000L);
        assertThat(progress.assets().getFirst().changeRate()).isZero();
        assertThat(progress.histories().get("1")).containsExactly(new GameProgress.PricePoint(1, 10_000L));
        assertThat(progress.positions()).isEmpty();
        assertThat(progress.trades()).isEmpty();
    }

    @Test
    void rejectsEmptyCatalog() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> GameProgress.start(game, List.of(), List.of()));
    }

    @ParameterizedTest
    @ValueSource(longs = {0L, -1L})
    void rejectsNonPositivePrice(long price) {
        AssetCatalogItem invalid = new AssetCatalogItem(1, "TEST", "종목", "기술", price);
        assertThatIllegalArgumentException()
                .isThrownBy(() -> GameProgress.start(game, List.of(invalid), List.of()));
    }

    @Test
    void rejectsDuplicateAssetIds() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> GameProgress.start(game, List.of(asset, asset), List.of()));
    }
}