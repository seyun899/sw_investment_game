package com.sw.investmentgame.game.domain;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;

/** Information only: no grade, price effect, cash effect or augment is a news property. */
public final class NewsCatalog {
    public record News(String id, String title, String description, int weight, int earliestMonth) {}

    private static final List<News> NEWS = List.of(
            news("n01", "소행성 궤도 오차 관측", "관측소가 소행성 군집의 예측 경로와 실제 위치 사이의 오차를 보고했습니다."),
            news("n02", "궤도 중계 신호 지연", "여러 궤도 중계소에서 원인을 알 수 없는 신호 지연이 기록됐습니다."),
            news("n03", "파편 밀도 경보", "행성 외곽의 미세 파편 밀도가 안전 기준에 근접했습니다."),
            news("n04", "항성 주기 불규칙 관측", "항성의 방출 주기가 관측 모델과 다른 패턴을 보이고 있습니다."),
            news("n05", "위성 제어 시각 불일치", "위성 제어망의 시각 정보가 지상 기준시와 어긋나기 시작했습니다."),
            news("n06", "무인 함대 표식 포착", "장거리 탐사기가 소속 미상의 무인 함대에서 반복되는 표식을 촬영했습니다."),
            news("n07", "방위망 공명 신호", "행성 방위망 센서가 외부 신호와 공명하는 현상이 확인됐습니다."),
            news("n08", "미확인 에너지 잔향", "심우주 탐사 장비가 기존 분류에 없는 에너지 잔향을 검출했습니다."),
            news("n09", "공명 제어식 복원", "연구진이 오래된 관측 자료에서 에너지 공명을 제어하는 수식을 복원했습니다."),
            news("n10", "비접촉 언어 규약 수신", "외부 문명이 보낸 것으로 추정되는 언어 교환 규약이 수신됐습니다."),
            news("n11", "중립 교역 좌표 공개", "외교 채널에 중립 구역의 교역 회합 좌표가 등록됐습니다."),
            news("n12", "국소 중력 접힘 관측", "외곽 항로에서 두 지점의 거리 측정값이 일시적으로 짧아졌습니다."),
            news("n13", "위상 기준점 동기화", "멀리 떨어진 탐사 부표들이 같은 위상 기준점을 보고했습니다."),
            news("n14", "회랑 탐사선 귀환", "무인 탐사선이 미지의 회랑을 통과한 뒤 원래 좌표로 귀환했습니다."),
            news("n15", "극한 환경 포자 발견", "얼음 위성의 시료에서 극한 환경에서도 구조를 유지하는 포자가 발견됐습니다."),
            news("n16", "생체 차폐막 분석", "연구진이 우주 방사선을 흡수하는 생체막의 구조를 해독했습니다."),
            news("n17", "의료 배양실 안정화", "궤도 의료 배양실이 새로운 시료의 연속 배양 기록을 확보했습니다."),
            news("n18", "분산 기록 합의 신호", "행성 간 기록 장치들이 통신 공백 속에서도 동일한 합의 신호를 남겼습니다.")
    );

    private NewsCatalog() {}

    private static News news(String id, String title, String description) {
        return new News(id, title, description, 1, 1);
    }

    public static List<News> all() { return NEWS; }

    public static Map<String, Integer> discover(long seed, int closingMonth, Map<String, Integer> discovered) {
        // Separate random stream: changes to augments/surprises cannot reroll news.
        var random = new SplittableRandom(seed ^ 0x4E4557535F43484EL ^ (closingMonth * 0x9E3779B97F4A7C15L));
        var candidates = new ArrayList<>(NEWS.stream()
                .filter(news -> !discovered.containsKey(news.id()) && closingMonth >= news.earliestMonth()).toList());
        var result = new LinkedHashMap<>(discovered);
        int count = random.nextInt(100) < 35 ? 2 : 1;
        for (int i = 0; i < count && !candidates.isEmpty(); i++) {
            int ticket = random.nextInt(candidates.stream().mapToInt(News::weight).sum());
            int index = 0;
            while (ticket >= candidates.get(index).weight()) ticket -= candidates.get(index++).weight();
            var chosen = candidates.remove(index);
            result.putIfAbsent(chosen.id(), closingMonth);
        }
        return Map.copyOf(result);
    }
}
