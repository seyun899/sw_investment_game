package com.sw.investmentgame.game.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/** The only source of news-to-special-event relationships; independent of normal events. */
public final class SpecialEventCatalog {
    public record SpecialEvent(String id, String title, String description, List<String> requiredNewsIds,
            List<GameProgress.EventEffect> effects, long cashDelta, int extraMonthsSkipped, String requiredQuestId) {
        public SpecialEvent {
            requiredNewsIds = List.copyOf(requiredNewsIds);
            effects = List.copyOf(effects);
            if (requiredNewsIds.isEmpty() || Set.copyOf(requiredNewsIds).size() != requiredNewsIds.size()) {
                throw new IllegalArgumentException("서로 다른 뉴스 조건이 필요합니다.");
            }
        }
    }

    // This order also determines the effect order for simultaneous completions.
    private static final List<SpecialEvent> EVENTS = List.of(
            event("s01", "궤도 파편 연쇄 재난", "파편 충돌이 중계망을 휩쓸었습니다. 복구 기간 동안 거래 기회를 잃고 시장이 위축됩니다.",
                    List.of("n01", "n02", "n03"), List.of(effect("전체", "-0.06")), 0, 1),
            event("s02", "행성 중계 격자 단절", "항성 간섭과 제어 오차가 겹치며 중계 격자가 단절됐습니다.",
                    List.of("n02", "n04", "n05"), List.of(effect("기술", "-0.07"), effect("외계 교류", "-0.06")), 0, 0),
            event("s03", "자율 방위망 오인 교전", "무인 함대의 신호를 잘못 판독한 방위망이 경계 구역을 봉쇄했습니다.",
                    List.of("n06", "n05", "n07"), List.of(effect("방산", "0.08"), effect("여행", "-0.06"), effect("외계 교류", "-0.05")), 0, 0),
            event("s04", "항성 공명 발전 개시", "복원된 공명식으로 새 에너지원의 안정적인 제어가 가능해졌습니다.",
                    List.of("n04", "n08", "n09"), List.of(effect("에너지", "0.08"), effect("기술", "0.06"), effect("자원", "-0.04")), 0, 0),
            event("s05", "첫 비접촉 교역로 개방", "무인 함대와 언어 규약을 공유해 중립 교역로를 열었습니다. 교역 참여 지원금이 지급됩니다.",
                    List.of("n06", "n10", "n11"), List.of(effect("외계 교류", "0.08"), effect("여행", "0.04")), 400_000, 0),
            event("s06", "웜홀 회랑 안정화", "귀환 기록과 위상 좌표를 결합해 안전한 단거리 회랑을 확보했습니다.",
                    List.of("n12", "n13", "n14"), List.of(effect("여행", "0.07"), effect("건설", "0.05")), 0, 0),
            event("s07", "궤도 재생 의료망 가동", "포자와 생체막 연구가 궤도 의료 시설에서 재생 치료 체계로 완성됐습니다.",
                    List.of("n15", "n16", "n17"), List.of(effect("바이오", "0.08"), effect("건설", "0.03")), 0, 0),
            event("s08", "성간 기록 합의망 출범", "서로 다른 문명의 기록 장치가 공통 규약에 합의했습니다. 결제 기록의 신뢰도가 높아집니다.",
                    List.of("n10", "n13", "n18"), List.of(effect("기술", "0.05"), effect("외계 교류", "0.06")), 200_000, 0)
    );

    static {
        Set<String> ids = NewsCatalog.all().stream().map(NewsCatalog.News::id).collect(Collectors.toSet());
        if (EVENTS.stream().anyMatch(event -> !ids.containsAll(event.requiredNewsIds()))) {
            throw new IllegalStateException("특수 이벤트에 존재하지 않는 뉴스 조건이 있습니다.");
        }
    }

    private SpecialEventCatalog() {}

    private static GameProgress.EventEffect effect(String category, String rate) {
        return new GameProgress.EventEffect(category, new BigDecimal(rate));
    }

    private static SpecialEvent event(String id, String title, String description, List<String> news,
            List<GameProgress.EventEffect> effects, long cashDelta, int skip) {
        return new SpecialEvent(id, title, description, news, effects, cashDelta, skip, null);
    }

    public static List<SpecialEvent> all() { return EVENTS; }

    public static List<SpecialEvent> ready(Map<String, Integer> news,
            List<EventChainProgress.SpecialOccurrence> history, Set<String> completedQuests) {
        Set<String> occurred = history.stream().map(EventChainProgress.SpecialOccurrence::eventId).collect(Collectors.toSet());
        return EVENTS.stream().filter(event -> !occurred.contains(event.id()))
                .filter(event -> event.requiredQuestId() == null || completedQuests.contains(event.requiredQuestId()))
                .filter(event -> news.keySet().containsAll(event.requiredNewsIds())).toList();
    }

    public static Map<String, Long> applyEffects(List<GameProgress.Asset> assets, Map<String, Long> currentPrices,
            SpecialEvent event) {
        var prices = new LinkedHashMap<>(currentPrices);
        for (var asset : assets) {
            // Preserve the existing game's fixed-price asset rule.
            if (asset.minChangeRate().compareTo(asset.maxChangeRate()) == 0) continue;
            BigDecimal rate = event.effects().stream()
                    .filter(effect -> "전체".equals(effect.category())
                            || normalize(effect.category()).equals(normalize(asset.category())))
                    .map(GameProgress.EventEffect::rate).reduce(BigDecimal.ZERO, BigDecimal::add);
            prices.put(asset.id(), BigDecimal.valueOf(prices.get(asset.id())).multiply(BigDecimal.ONE.add(rate))
                    .setScale(0, RoundingMode.HALF_UP).max(BigDecimal.ONE).longValueExact());
        }
        return Map.copyOf(prices);
    }

    private static String normalize(String category) {
        return "세계 교류".equals(category) ? "외계 교류" : category;
    }
}
