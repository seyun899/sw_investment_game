package com.sw.investmentgame.game.persistence;

import com.sw.investmentgame.game.domain.AssetCatalogItem;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.Immutable;

@Entity
@Immutable
@Table(name = "vw_assets")
public class AssetEntity {

    @Id
    private int id;
    private String symbol;
    private String name;
    private String category;
    @Column(name = "initial_price")
    private long initialPrice;

    protected AssetEntity() {
    }

    public AssetCatalogItem toCatalogItem() {
        return new AssetCatalogItem(id, symbol, name, category, initialPrice);
    }
}
