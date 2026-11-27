package com.sw.investmentgame.game.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.ByteBuffer;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;

public final class SpecialEventCatalog {

    public static final int NEWS_TRIGGER_THRESHOLD = 3; 
    public static final int SURPRISE_PROBABILITY_PERCENT = 30; 

    public enum SurpriseMode {
        STANDALONE,     
        INCLUDE_MARKET  
    }

    public record SurpriseEvent(
            String id,
            String title,
            String description,
            SurpriseMode mode,
            String targetCategory,
            BigDecimal rateDelta,
            long cashDelta) {
    }

    public record SpecialEvent(
            String id,
            String title,
            String description,
            int extraMonthsSkipped,
            BigDecimal allCategoryRateDelta) {
    }

    private static final List<AugmentOption> AUGMENT_POOL = List.of(
            new AugmentOption("aug-tech-surge", "AI·통신 과열 증강",
                    "다음 2개월간 기술 카테고리 변동률 +2.0%p",
                    AugmentOption.EffectType.CATEGORY_RATE_BONUS, "기술", new BigDecimal("0.02"), 2),
            new AugmentOption("aug-bio-boom", "바이오 파이프라인 증강",
                    "다음 2개월간 바이오 카테고리 변동률 +2.0%p",
                    AugmentOption.EffectType.CATEGORY_RATE_BONUS, "바이오", new BigDecimal("0.02"), 2),
            new AugmentOption("aug-energy-grid", "초전도 그리드 증강",
                    "다음 2개월간 에너지 카테고리 변동률 +2.0%p",
                    AugmentOption.EffectType.CATEGORY_RATE_BONUS, "에너지", new BigDecimal("0.02"), 2),
            new AugmentOption("aug-space-trade", "성간 항로 개척 증강",
                    "다음 2개월간 외계 교류 카테고리 변동률 +2.5%p",
                    AugmentOption.EffectType.CATEGORY_RATE_BONUS, "외계 교류", new BigDecimal("0.025"), 2),
            new AugmentOption("aug-seed-grant", "긴급 유동성 수혈",
                    "즉시 현금 500,000원 지급",
                    AugmentOption.EffectType.CASH_BONUS, null, new BigDecimal("500000"), 0),
            new AugmentOption("aug-market-wind", "우주 순풍",
                    "다음 1개월간 전체 종목 변동률 +1.0%p",
                    AugmentOption.EffectType.ALL_RATE_BONUS, null, new BigDecimal("0.01"), 1)
    );

    private static final List<SurpriseEvent> SURPRISE_POOL = List.of(
            new SurpriseEvent("sur-flash-rally", "돌발 단타 매수세 유입",
                    "턴 마감 직전 단기 매수세가 몰리며 기술 종목이 추가 상승했습니다.",
                    SurpriseMode.INCLUDE_MARKET, "기술", new BigDecimal("0.015"), 0L),
            new SurpriseEvent("sur-supply-glitch", "돌발 물류 병목",
                    "항만/궤도 물류 차질이 발생해 자원 종목에 추가 하방 압력이 가해졌습니다.",
                    SurpriseMode.INCLUDE_MARKET, "자원", new BigDecimal("-0.015"), 0L),
            new SurpriseEvent("sur-dividend-drop", "돌발 특별 배당 지급",
                    "보유 포트폴리오 운영 지원금 300,000원이 별도로 입금되었습니다.",
                    SurpriseMode.STANDALONE, null, BigDecimal.ZERO, 300_000L),
            new SurpriseEvent("sur-solar-flare-mini", "돌발 소형 자기 폭풍",
                    "단기 통신 노이즈로 전체 종목에 소폭 변동이 발생했습니다.",
                    SurpriseMode.STANDALONE, "기술", new BigDecimal("-0.01"), 0L)
    );

    private static final SpecialEvent DISASTER_SPECIAL_EVENT = new SpecialEvent(
            "spc-orbital-cataclysm",
            "특수 재난: 궤도 대재난 발발",
            "누적된 긴급 뉴스 트리거가 임계치에 도달해 대재난이 발생했습니다. 시장 혼란으로 1개월이 추가로 경과합니다.",
            1,
            new BigDecimal("-0.02")
    );

    private SpecialEventCatalog() {
    }

    public static List<AugmentOption> rollThreeAugments(long seed, int targetMonth) {
        List<AugmentOption> copy = new ArrayList<>(AUGMENT_POOL);
        Collections.shuffle(copy, new java.util.Random(hash(seed, targetMonth, 101)));
        return List.copyOf(copy.subList(0, Math.min(3, copy.size())));
    }

    public static SurpriseEvent rollSurpriseEvent(long seed, int targetMonth) {
        SplittableRandom random = new SplittableRandom(hash(seed, targetMonth, 202));
        if (random.nextInt(100) >= SURPRISE_PROBABILITY_PERCENT) {
            return null;
        }
        return SURPRISE_POOL.get(random.nextInt(SURPRISE_POOL.size()));
    }

    public static boolean isNewsTrigger(MarketEventCatalog.EventDefinition event) {
        if (event == null) {
            return false;
        }
        return event.grade() == 1;
    }

    public static SpecialEvent disasterSpecialEvent() {
        return DISASTER_SPECIAL_EVENT;
    }

    public static Map<String, Long> applyAugmentsAndSurprise(
            List<GameProgress.Asset> assets,
            Map<String, Long> currentPrices,
            List<ActiveAugment> activeAugments,
            SurpriseEvent surpriseEvent) {
        Map<String, Long> prices = new LinkedHashMap<>(currentPrices);
        for (GameProgress.Asset asset : assets) {
            boolean pinned = asset.minChangeRate().compareTo(asset.maxChangeRate()) == 0;
            if (pinned) {
                continue;
            }
            BigDecimal extraRate = BigDecimal.ZERO;
            if (activeAugments != null) {
                for (ActiveAugment aug : activeAugments) {
                    if (aug.remainingMonths() <= 0) {
                        continue;
                    }
                    if (aug.effectType() == AugmentOption.EffectType.ALL_RATE_BONUS) {
                        extraRate = extraRate.add(aug.value());
                    } else if (aug.effectType() == AugmentOption.EffectType.CATEGORY_RATE_BONUS
                            && normalizeCategory(aug.targetCategory()).equals(normalizeCategory(asset.category()))) {
                        extraRate = extraRate.add(aug.value());
                    }
                }
            }
            if (surpriseEvent != null
                    && surpriseEvent.mode() == SurpriseMode.INCLUDE_MARKET
                    && surpriseEvent.rateDelta() != null
                    && (surpriseEvent.targetCategory() == null
                    || normalizeCategory(surpriseEvent.targetCategory()).equals(normalizeCategory(asset.category())))) {
                extraRate = extraRate.add(surpriseEvent.rateDelta());
            }
            if (extraRate.signum() != 0) {
                long base = prices.get(asset.id());
                long updated = BigDecimal.valueOf(base)
                        .multiply(BigDecimal.ONE.add(extraRate))
                        .setScale(0, RoundingMode.HALF_UP)
                        .max(BigDecimal.ONE)
                        .longValueExact();
                prices.put(asset.id(), updated);
            }
        }
        return Map.copyOf(prices);
    }

    private static String normalizeCategory(String category) {
        if ("세계 교류".equals(category) || "외계 교류".equals(category)) {
            return "외계 교류";
        }
        return category == null ? "" : category;
    }

    private static long hash(long seed, int month, int salt) {
        try {
            byte[] bytes = ByteBuffer.allocate(16).putLong(seed).putInt(month).putInt(salt).array();
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(bytes);
            return ByteBuffer.wrap(digest).getLong();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}