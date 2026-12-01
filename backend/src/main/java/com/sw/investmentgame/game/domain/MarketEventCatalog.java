package com.sw.investmentgame.game.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.ByteBuffer;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SplittableRandom;
import java.util.stream.Collectors;

public final class MarketEventCatalog {

    public record Effect(String category, BigDecimal rate) {
        public Effect(String category, String rate) {
            this(category, new BigDecimal(rate));
        }
    }

    public record EventDefinition(String id, int grade, String title, String description, List<Effect> effects,
            boolean questEvent, long cashDelta) {
        public EventDefinition {
            effects = List.copyOf(effects);
        }

        public EventDefinition(String id, int grade, String title, String description, List<Effect> effects) {
            this(id, grade, title, description, effects, false, 0L);
        }
    }

    private static final List<EventDefinition> EVENTS = List.of(
            new EventDefinition("alien-visit", 1, "외계 사절단 공식 방문",
                    "외계 사절단이 지구를 공식 방문했습니다. 기술·의학 교류가 시작되고, 방문 행사와 관광 상품이 주목받습니다.",
                    List.of(new Effect("외계 교류", "0.1"), new Effect("기술", "0.0875"), new Effect("바이오", "0.075"), new Effect("여행", "0.0625"), new Effect("엔터", "0.075"))),
            new EventDefinition("general-ai", 1, "범용 AI 상용화",
                    "다양한 업무를 수행하는 AI가 상용화됩니다. 산업 자동화와 데이터센터 투자가 늘고, 전력·방위·콘텐츠 분야의 수요가 증가합니다.",
                    List.of(new Effect("기술", "0.1"), new Effect("에너지", "0.075"), new Effect("건설", "0.0625"), new Effect("방산", "0.075"), new Effect("엔터", "0.0625"))),
            new EventDefinition("alien-virus", 1, "외계 바이러스 확산",
                    "외계 바이러스가 지구 곳곳으로 확산됩니다. 치료제 개발 수요가 증가하고, 이동·공연·교역·건설 활동이 제한됩니다.",
                    List.of(new Effect("바이오", "0.1"), new Effect("여행", "-0.075"), new Effect("엔터", "-0.06"), new Effect("외계 교류", "-0.06"), new Effect("건설", "-0.045"))),
            new EventDefinition("solar-storm", 1, "초강력 태양 폭풍",
                    "초강력 태양 폭풍이 지구를 강타했습니다. 전력망과 위성이 손상되고, 항공·통신·방위 체계에 차질이 발생합니다.",
                    List.of(new Effect("에너지", "-0.075"), new Effect("기술", "-0.06"), new Effect("여행", "-0.06"), new Effect("방산", "-0.045"), new Effect("외계 교류", "-0.06"))),
            new EventDefinition("new-continent", 1, "새로운 대륙 출현",
                    "바다에서 새로운 대륙이 솟아올랐습니다. 자원 개발과 도시 건설이 시작되며 탐험 관광과 영토 방위 수요가 증가합니다.",
                    List.of(new Effect("자원", "0.1"), new Effect("건설", "0.1"), new Effect("에너지", "0.075"), new Effect("여행", "0.075"), new Effect("방산", "0.075"))),
            new EventDefinition("alien-invasion-declaration", 1, "외계 문명, 지구 침공 선전포고",
                    "정체를 알 수 없는 외계 함대가 지구 궤도에 나타나 지구 연합에 항복을 요구하는 최후통첩을 보냈습니다. 각국은 방위 체계를 강화하고 우주 기지를 비상 가동하며, 지구와 외계 문명 간 교역과 외교는 급속히 얼어붙고 있습니다.",
                    List.of(new Effect("방산", "0.125"), new Effect("에너지", "0.1"), new Effect("건설", "0.1"), new Effect("외계 교류", "-0.075"), new Effect("여행", "-0.06"), new Effect("엔터", "-0.06"))),
            new EventDefinition("city-renewal", 2, "노후 도시 재건 사업 승인",
                    "노후 도시 재건 사업이 승인됐습니다. 대규모 건설 예산이 편성되어 건설 자재와 전력 수요가 증가합니다.",
                    List.of(new Effect("건설", "0.075"), new Effect("자원", "0.0625"), new Effect("에너지", "0.05"))),
            new EventDefinition("lunar-mine", 2, "달 희토류 광산 가동",
                    "달의 희토류 광산이 가동을 시작했습니다. 채굴 장비와 전력 시설이 투입되고 우주 자원 개발이 본격화됩니다.",
                    List.of(new Effect("자원", "0.075"), new Effect("기술", "0.0625"), new Effect("에너지", "0.05"))),
            new EventDefinition("thermal-metal", 2, "화산에서 신물질 발견",
                    "화산 분출물에서 에너지 신소재가 발견됩니다. 자원 개발에 대한 기대가 커지지만 화산재로 관광과 항공 운항이 중단됩니다.",
                    List.of(new Effect("자원", "0.075"), new Effect("에너지", "0.0625"), new Effect("여행", "-0.0375"))),
            new EventDefinition("recycling-microbe", 2, "폐기물 분해 미생물 상용화",
                    "폐플라스틱 분해 미생물이 상용화됩니다. 바이오 산업과 원료 재활용이 확대되며 신규 자원과 화석연료 수요가 감소합니다.",
                    List.of(new Effect("바이오", "0.075"), new Effect("자원", "-0.03"), new Effect("에너지", "-0.03"))),
            new EventDefinition("fusion-power", 2, "핵융합 발전 실증 성공",
                    "핵융합 발전 실증에 성공했습니다. 발전과 제어 기술에 투자가 몰리고 기존 발전 연료의 수요 감소가 예상됩니다.",
                    List.of(new Effect("에너지", "0.075"), new Effect("기술", "0.0625"), new Effect("자원", "-0.03"))),
            new EventDefinition("rare-earth-ban", 2, "희토류 수출 금지",
                    "주요 수출국이 희토류 수출을 금지했습니다. 대체 공급업체의 가치는 오르지만 전자 장비와 무기 생산은 차질을 빚습니다.",
                    List.of(new Effect("자원", "0.075"), new Effect("기술", "-0.0375"), new Effect("방산", "-0.0375"))),
            new EventDefinition("aurora-tourism", 3, "전 세계 오로라 관측 열풍",
                    "세계 곳곳에서 오로라가 관측됩니다. 환상적인 하늘을 보려는 여행객이 늘며 오로라 관광 상품이 매진되고 있습니다.",
                    List.of(new Effect("여행", "0.05"))),
            new EventDefinition("platform-outage", 3, "콘텐츠 플랫폼 전면 먹통",
                    "대형 콘텐츠 플랫폼이 운영 실수로 멈췄습니다. 공연 중계와 유료 콘텐츠 판매가 중단되어 관련 엔터 기업에 손실이 발생합니다.",
                    List.of(new Effect("엔터", "-0.03"))),
            new EventDefinition("alien-cure", 3, "희귀 외계 감염 치료제 승인",
                    "희귀 외계 감염병 치료제가 승인됐습니다. 최초 치료제의 개발과 생산을 맡은 바이오 기업에 대한 기대가 높아집니다.",
                    List.of(new Effect("바이오", "0.05"))),
            new EventDefinition("energy-curfew", 3, "행성 연합, 심야 절전 협약 발표",
                    "여러 행성이 심야 시간대 전력 사용을 줄이기로 합의했습니다. 에너지 기업의 단기 판매 전망이 낮아집니다.",
                    List.of(new Effect("에너지", "-0.03"))),
            new EventDefinition("asteroid-strike", 3, "소행성 광산 노동조합 전면 파업",
                    "안전 기준과 작업 시간 문제로 주요 소행성 광산의 채굴이 중단됐습니다. 원자재 공급 차질이 우려됩니다.",
                    List.of(new Effect("자원", "-0.045"))),
            new EventDefinition("currency-adoption", 3, "외계 문명, 지구 통화 결제망에 합류",
                    "한 외계 문명이 지구 통화를 공식 교역 수단으로 채택했습니다. 성간 결제망의 거래량 증가가 기대됩니다.",
                    List.of(new Effect("외계 교류", "0.075"))),
            new EventDefinition("modular-habitat", 3, "저중력 조립식 거주 모듈 안전 인증 통과",
                    "조립 시간을 크게 줄인 우주 거주 모듈이 정식 인증을 받았습니다. 신규 기지 건설 계약이 기대됩니다.",
                    List.of(new Effect("건설", "0.075"))),
            new EventDefinition("defense-drill", 3, "행성 방위 훈련, 모의 침공 차단 실패",
                    "합동 방위 훈련에서 방어망의 취약점이 드러났습니다. 관련 체계의 긴급 보완 논의가 시작됩니다.",
                    List.of(new Effect("방산", "-0.03"))),
            new EventDefinition("quantum-communication", 3, "양자 암호 통신, 성간 거리 전송 성공",
                    "양자 암호 메시지를 성간 거리에서 손실 없이 전달하는 데 성공해 차세대 통신 기술에 관심이 쏠립니다.",
                    List.of(new Effect("기술", "0.075"))),
            new EventDefinition("zero-g-sports-league", 2, "무중력 행성 간 스포츠 리그 출범",
                    "각 행성 거주지를 대표하는 팀이 참가하는 무중력 스포츠 리그가 시작됩니다. 경기 중계와 관람 여행, 경기장 전력 수요가 늘어납니다.",
                    List.of(new Effect("엔터", "0.05"), new Effect("여행", "0.05"), new Effect("에너지", "0.05"))),
            new EventDefinition("asteroid-deflection-test", 2, "소행성 충돌 편향 실험 성공",
                    "무인 시험선이 소행성의 궤도를 바꾸는 데 성공했습니다. 행성 방위와 우주 관측 기술의 중요성이 커집니다.",
                    List.of(new Effect("방산", "0.05"), new Effect("기술", "0.05"), new Effect("에너지", "0.05")))
    );

    private static final List<EventDefinition> ALL = java.util.stream.Stream.concat(EVENTS.stream(),
            ExpandedEventCatalog.EVENTS.stream()).toList();

    private MarketEventCatalog() {
    }

    public static List<EventDefinition> all() {
        return ALL;
    }

    public static List<AugmentOption> choices(long seed, int month, List<GameProgress.OccurredEvent> history) {
        return choices(seed, month, history, Set.of());
    }

    public static List<AugmentOption> choices(long seed, int month, List<GameProgress.OccurredEvent> history,
            Set<String> completedQuestIds) {
        Set<String> selected = history.stream().map(GameProgress.OccurredEvent::eventId).collect(Collectors.toSet());
        var pool = new java.util.ArrayList<>(EVENTS);
        pool.addAll(QuestEventCatalog.unlocked(completedQuestIds));
        var candidates = new java.util.ArrayList<>(pool.stream().filter(event -> !selected.contains(event.id())).toList());
        if (candidates.size() < 3) candidates = new java.util.ArrayList<>(EVENTS);
        java.util.Collections.shuffle(candidates, new java.util.Random(hashSeedAndMonth(seed, month)));
        var offered = new java.util.ArrayList<>(candidates.subList(0, 3));
        var expansion = ExpandedEventCatalog.EVENTS.stream().filter(e -> !selected.contains(e.id())).toList();
        // Keep earned quest draws and reserve one ordinary slot for the expansion.
        var random = new SplittableRandom(hashSeedAndMonth(seed, month));
        for (int i = offered.size() - 1; i >= 0 && !expansion.isEmpty(); i--) {
            if (!offered.get(i).questEvent()) {
                offered.set(i, expansion.get(random.nextInt(expansion.size())));
                break;
            }
        }
        return offered.stream().map(AugmentOption::fromNormalEvent).toList();
    }

    public static EventDefinition pickEvent(long seed, int month, List<GameProgress.OccurredEvent> history) {
        Set<String> usedIds = history == null ? Set.of()
                : history.stream().map(GameProgress.OccurredEvent::eventId).collect(Collectors.toSet());
        List<EventDefinition> candidates = EVENTS.stream()
                .filter(event -> !usedIds.contains(event.id()))
                .toList();
        if (candidates.isEmpty()) {
            candidates = EVENTS;
        }
        long deterministicSeed = hashSeedAndMonth(seed, month);
        int index = new SplittableRandom(deterministicSeed).nextInt(candidates.size());
        return candidates.get(index);
    }

    public static Map<String, Long> applyEffects(
            List<GameProgress.Asset> assets,
            Map<String, Long> basePrices,
            EventDefinition event) {
        if (event == null || event.effects().isEmpty() || basePrices == null) {
            return basePrices;
        }
        var ids = assets.stream().map(GameProgress.Asset::id).collect(java.util.stream.Collectors.toSet());
        if (ids.isEmpty() || ids.size() != assets.size()
                || !basePrices.keySet().equals(ids)
                || basePrices.values().stream().anyMatch(price -> price == null || price <= 0)) {
            throw new MonthException(MonthException.Reason.INVALID_MARKET_RESPONSE, "가격 계산 응답이 올바르지 않습니다.");
        }
        Map<String, Long> adjusted = new LinkedHashMap<>();
        for (GameProgress.Asset asset : assets) {
            long basePrice = basePrices.get(asset.id());
            boolean isPinnedRange = asset.minChangeRate().compareTo(asset.maxChangeRate()) == 0;
            BigDecimal rate = isPinnedRange ? BigDecimal.ZERO : findCategoryRate(event, asset.category());
            if (rate.signum() == 0) {
                adjusted.put(asset.id(), basePrice);
            } else {
                long newPrice = BigDecimal.valueOf(basePrice)
                        .multiply(BigDecimal.ONE.add(rate))
                        .setScale(0, RoundingMode.HALF_UP)
                        .max(BigDecimal.ONE)
                        .longValueExact();
                adjusted.put(asset.id(), newPrice);
            }
        }
        return Map.copyOf(adjusted);
    }

    public static BigDecimal findCategoryRate(EventDefinition event, String assetCategory) {
        String normalizedAssetCategory = normalizeCategory(assetCategory);
        return event.effects().stream()
                .filter(effect -> normalizeCategory(effect.category()).equals(normalizedAssetCategory))
                .map(Effect::rate)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static String normalizeCategory(String category) {
        if ("세계 교류".equals(category) || "외계 교류".equals(category)) {
            return "외계 교류";
        }
        return category == null ? "" : category;
    }

    private static long hashSeedAndMonth(long seed, int month) {
        try {
            byte[] bytes = ByteBuffer.allocate(12).putLong(seed).putInt(month).array();
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(bytes);
            return ByteBuffer.wrap(digest).getLong();
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }
}
