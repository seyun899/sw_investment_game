package com.sw.investmentgame.game.domain;

import java.util.List;
import java.util.Set;

/** Quest completion adds cards to the same pool and draw used by normal events. */
public final class QuestEventCatalog {
    public static final String PRIMARY_CAPITAL_QUEST = "primary-capital-goal";

    private static final List<MarketEventCatalog.EventDefinition> EVENTS = List.of(
            new MarketEventCatalog.EventDefinition("q01", 1, "성간 투자 프로젝트 초청",
                    "첫 자산 목표를 달성한 투자자에게 성간 공동 투자 프로젝트의 초청장이 도착했습니다. 기술·건설·외계 교류 산업이 상승하고 참여 지원금 50만 원이 지급됩니다.",
                    List.of(new MarketEventCatalog.Effect("기술", "0.12"), new MarketEventCatalog.Effect("건설", "0.10"),
                            new MarketEventCatalog.Effect("외계 교류", "0.10")), true, 500_000L),
            new MarketEventCatalog.EventDefinition("q02", 1, "항성 에너지 투자 협약",
                    "첫 자산 목표를 달성한 투자자들이 항성 발전소의 공동 투자 협약을 체결했습니다. 에너지·기술 산업이 성장하지만 기존 자원 수요는 줄어듭니다. 참여 지원금 30만 원이 지급됩니다.",
                    List.of(new MarketEventCatalog.Effect("에너지", "0.12"), new MarketEventCatalog.Effect("기술", "0.08"),
                            new MarketEventCatalog.Effect("자원", "-0.04")), true, 300_000L),
            new MarketEventCatalog.EventDefinition("q03", 1, "궤도 재생 의료 특구",
                    "첫 자산 목표를 달성한 투자자의 자금으로 궤도 재생 의료 특구가 조성됩니다. 바이오·건설·여행 산업이 성장하고 참여 지원금 20만 원이 지급됩니다.",
                    List.of(new MarketEventCatalog.Effect("바이오", "0.14"), new MarketEventCatalog.Effect("건설", "0.08"),
                            new MarketEventCatalog.Effect("여행", "0.05")), true, 200_000L),
            new MarketEventCatalog.EventDefinition("q04", 1, "심우주 자원 공동 개발",
                    "첫 자산 목표를 달성한 투자자에게 심우주 광산 공동 개발 참여권이 주어집니다. 자원·에너지·건설 산업이 성장하고 탐사 지원금 25만 원이 지급됩니다.",
                    List.of(new MarketEventCatalog.Effect("자원", "0.13"), new MarketEventCatalog.Effect("에너지", "0.08"),
                            new MarketEventCatalog.Effect("건설", "0.07")), true, 250_000L),
            new MarketEventCatalog.EventDefinition("q05", 1, "웜홀 관광 노선 개통",
                    "첫 자산 목표를 달성한 투자자의 공동 투자로 웜홀 관광 노선이 개통됩니다. 여행·외계 교류·엔터 산업이 성장하고 노선 개통 지원금 20만 원이 지급됩니다.",
                    List.of(new MarketEventCatalog.Effect("여행", "0.14"), new MarketEventCatalog.Effect("외계 교류", "0.08"),
                            new MarketEventCatalog.Effect("엔터", "0.08")), true, 200_000L),
            new MarketEventCatalog.EventDefinition("q06", 1, "행성 방위 기술 교류",
                    "첫 자산 목표를 달성한 투자자들이 행성 방위 기술 교류에 참여합니다. 공동 방위 연구로 방산·기술·외계 교류 산업이 성장하고 연구 지원금 25만 원이 지급됩니다.",
                    List.of(new MarketEventCatalog.Effect("방산", "0.13"), new MarketEventCatalog.Effect("기술", "0.08"),
                            new MarketEventCatalog.Effect("외계 교류", "0.06")), true, 250_000L));

    private QuestEventCatalog() {}

    public static List<MarketEventCatalog.EventDefinition> all() { return EVENTS; }

    public static List<MarketEventCatalog.EventDefinition> unlocked(Set<String> completedQuestIds) {
        return completedQuestIds.contains(PRIMARY_CAPITAL_QUEST) ? EVENTS : EVENTS.stream().filter(e -> completedQuestIds.contains(e.id())).toList();
    }
}
