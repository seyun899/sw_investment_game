package com.sw.investmentgame.game.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.ByteBuffer;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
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

    public record EventDefinition(String id, int grade, String title, String description, List<Effect> effects) {
    }

    private static final List<EventDefinition> EVENTS = buildEvents();

    private static List<EventDefinition> buildEvents() {
        List<EventDefinition> list = new ArrayList<>();

        list.addAll(List.of(
                new EventDefinition("alien-visit", 1, "외계 사절단 공식 방문",
                        "외계 사절단이 지구를 공식 방문했습니다. 기술·의학 교류가 시작되고, 방문 행사와 관광 상품이 주목받습니다.",
                        List.of(new Effect("외계 교류", "0.04"), new Effect("기술", "0.035"), new Effect("바이오", "0.03"), new Effect("여행", "0.025"), new Effect("엔터", "0.03"))),
                new EventDefinition("general-ai", 1, "범용 AI 상용화",
                        "다양한 업무를 수행하는 AI가 상용화됩니다. 산업 자동화와 데이터센터 투자가 늘고, 전력·방위·콘텐츠 분야의 수요가 증가합니다.",
                        List.of(new Effect("기술", "0.04"), new Effect("에너지", "0.03"), new Effect("건설", "0.025"), new Effect("방산", "0.03"), new Effect("엔터", "0.025"))),
                new EventDefinition("alien-virus", 1, "외계 바이러스 확산",
                        "외계 바이러스가 지구 곳곳으로 확산됩니다. 치료제 개발 수요가 증가하고, 이동·공연·교역·건설 활동이 제한됩니다.",
                        List.of(new Effect("바이오", "0.04"), new Effect("여행", "-0.05"), new Effect("엔터", "-0.04"), new Effect("외계 교류", "-0.04"), new Effect("건설", "-0.03"))),
                new EventDefinition("solar-storm", 1, "초강력 태양 폭풍",
                        "초강력 태양 폭풍이 지구를 강타했습니다. 전력망과 위성이 손상되고, 항공·통신·방위 체계에 차질이 발생합니다.",
                        List.of(new Effect("에너지", "-0.05"), new Effect("기술", "-0.04"), new Effect("여행", "-0.04"), new Effect("방산", "-0.03"), new Effect("외계 교류", "-0.04"))),
                new EventDefinition("new-continent", 1, "새로운 대륙 출현",
                        "바다에서 새로운 대륙이 솟아올랐습니다. 자원 개발과 도시 건설이 시작되며 탐험 관광과 영토 방위 수요가 증가합니다.",
                        List.of(new Effect("자원", "0.04"), new Effect("건설", "0.04"), new Effect("에너지", "0.03"), new Effect("여행", "0.03"), new Effect("방산", "0.03"))),
                new EventDefinition("alien-invasion-declaration", 1, "외계 문명, 지구 침공 선전포고",
                        "정체를 알 수 없는 외계 함대가 지구 궤도에 나타나 지구 연합에 항복을 요구하는 최후통첩을 보냈습니다. 각국은 방위 체계를 강화하고 우주 기지를 비상 가동하며, 지구와 외계 문명 간 교역과 외교는 급속히 얼어붙고 있습니다.",
                        List.of(new Effect("방산", "0.05"), new Effect("에너지", "0.04"), new Effect("건설", "0.04"), new Effect("외계 교류", "-0.05"), new Effect("여행", "-0.04"), new Effect("엔터", "-0.04"))),
                new EventDefinition("city-renewal", 2, "노후 도시 재건 사업 승인",
                        "노후 도시 재건 사업이 승인됐습니다. 대규모 건설 예산이 편성되어 건설 자재와 전력 수요가 증가합니다.",
                        List.of(new Effect("건설", "0.03"), new Effect("자원", "0.025"), new Effect("에너지", "0.02"))),
                new EventDefinition("lunar-mine", 2, "달 희토류 광산 가동",
                        "달의 희토류 광산이 가동을 시작했습니다. 채굴 장비와 전력 시설이 투입되고 우주 자원 개발이 본격화됩니다.",
                        List.of(new Effect("자원", "0.03"), new Effect("기술", "0.025"), new Effect("에너지", "0.02"))),
                new EventDefinition("thermal-metal", 2, "화산에서 신물질 발견",
                        "화산 분출물에서 에너지 신소재가 발견됩니다. 자원 개발에 대한 기대가 커지지만 화산재로 관광과 항공 운항이 중단됩니다.",
                        List.of(new Effect("자원", "0.03"), new Effect("에너지", "0.025"), new Effect("여행", "-0.025"))),
                new EventDefinition("recycling-microbe", 2, "폐기물 분해 미생물 상용화",
                        "폐플라스틱 분해 미생물이 상용화됩니다. 바이오 산업과 원료 재활용이 확대되며 신규 자원과 화석연료 수요가 감소합니다.",
                        List.of(new Effect("바이오", "0.03"), new Effect("자원", "-0.02"), new Effect("에너지", "-0.02"))),
                new EventDefinition("fusion-power", 2, "핵융합 발전 실증 성공",
                        "핵융합 발전 실증에 성공했습니다. 발전과 제어 기술에 투자가 몰리고 기존 발전 연료의 수요 감소가 예상됩니다.",
                        List.of(new Effect("에너지", "0.03"), new Effect("기술", "0.025"), new Effect("자원", "-0.02"))),
                new EventDefinition("rare-earth-ban", 2, "희토류 수출 금지",
                        "주요 수출국이 희토류 수출을 금지했습니다. 대체 공급업체의 가치는 오르지만 전자 장비와 무기 생산은 차질을 빚습니다.",
                        List.of(new Effect("자원", "0.03"), new Effect("기술", "-0.025"), new Effect("방산", "-0.025"))),
                new EventDefinition("aurora-tourism", 3, "전 세계 오로라 관측 열풍",
                        "세계 곳곳에서 오로라가 관측됩니다. 환상적인 하늘을 보려는 여행객이 늘며 오로라 관광 상품이 매진되고 있습니다.",
                        List.of(new Effect("여행", "0.02"))),
                new EventDefinition("platform-outage", 3, "콘텐츠 플랫폼 전면 먹통",
                        "대형 콘텐츠 플랫폼이 운영 실수로 멈췄습니다. 공연 중계와 유료 콘텐츠 판매가 중단되어 관련 엔터 기업에 손실이 발생합니다.",
                        List.of(new Effect("엔터", "-0.02"))),
                new EventDefinition("alien-cure", 3, "희귀 외계 감염 치료제 승인",
                        "희귀 외계 감염병 치료제가 승인됐습니다. 최초 치료제의 개발과 생산을 맡은 바이오 기업에 대한 기대가 높아집니다.",
                        List.of(new Effect("바이오", "0.02"))),
                new EventDefinition("energy-curfew", 3, "행성 연합, 심야 절전 협약 발표",
                        "여러 행성이 심야 시간대 전력 사용을 줄이기로 합의했습니다. 에너지 기업의 단기 판매 전망이 낮아집니다.",
                        List.of(new Effect("에너지", "-0.02"))),
                new EventDefinition("asteroid-strike", 3, "소행성 광산 노동조합 전면 파업",
                        "안전 기준과 작업 시간 문제로 주요 소행성 광산의 채굴이 중단됐습니다. 원자재 공급 차질이 우려됩니다.",
                        List.of(new Effect("자원", "-0.03"))),
                new EventDefinition("currency-adoption", 3, "외계 문명, 지구 통화 결제망에 합류",
                        "한 외계 문명이 지구 통화를 공식 교역 수단으로 채택했습니다. 성간 결제망의 거래량 증가가 기대됩니다.",
                        List.of(new Effect("외계 교류", "0.03"))),
                new EventDefinition("modular-habitat", 3, "저중력 조립식 거주 모듈 안전 인증 통과",
                        "조립 시간을 크게 줄인 우주 거주 모듈이 정식 인증을 받았습니다. 신규 기지 건설 계약이 기대됩니다.",
                        List.of(new Effect("건설", "0.03"))),
                new EventDefinition("defense-drill", 3, "행성 방위 훈련, 모의 침공 차단 실패",
                        "합동 방위 훈련에서 방어망의 취약점이 드러났습니다. 관련 체계의 긴급 보완 논의가 시작됩니다.",
                        List.of(new Effect("방산", "-0.02"))),
                new EventDefinition("quantum-communication", 3, "양자 암호 통신, 성간 거리 전송 성공",
                        "양자 암호 메시지를 성간 거리에서 손실 없이 전달하는 데 성공해 차세대 통신 기술에 관심이 쏠립니다.",
                        List.of(new Effect("기술", "0.03"))),
                new EventDefinition("zero-g-sports-league", 2, "무중력 행성 간 스포츠 리그 출범",
                        "각 행성 거주지를 대표하는 팀이 참가하는 무중력 스포츠 리그가 시작됩니다. 경기 중계와 관람 여행, 경기장 전력 수요가 늘어납니다.",
                        List.of(new Effect("엔터", "0.02"), new Effect("여행", "0.02"), new Effect("에너지", "0.02"))),
                new EventDefinition("asteroid-deflection-test", 2, "소행성 충돌 편향 실험 성공",
                        "무인 시험선이 소행성의 궤도를 바꾸는 데 성공했습니다. 행성 방위와 우주 관측 기술의 중요성이 커집니다.",
                        List.of(new Effect("방산", "0.02"), new Effect("기술", "0.02"), new Effect("에너지", "0.02")))
        ));

        list.addAll(List.of(
                new EventDefinition("orbital-elevator-strike", 1, "궤도 엘리베이터 파업",
                        "궤도 물류 거점의 작업 중단으로 우주 화물 운송이 지연되고 있습니다. 외계 교류와 여행, 기술 부문에 차질이 생깁니다.",
                        List.of(new Effect("외계 교류", "-0.035"), new Effect("여행", "-0.03"), new Effect("기술", "-0.02"))),
                new EventDefinition("orbital-beacon-signal", 1, "심우주 미확인 신호 수신",
                        "관측소에서 정체불명의 고출력 신호가 포착되며 외계 교류와 기술, 방산 분야의 기대와 경계가 동시에 커지고 있습니다.",
                        List.of(new Effect("외계 교류", "0.035"), new Effect("기술", "0.03"), new Effect("방산", "0.02"))),
                new EventDefinition("bio-synthetic-organ", 2, "합성 장기 이식 임상 성공",
                        "인공 장기 임상 시험이 성공적으로 마무리되며 바이오 산업과 의료 관련 기술 수요가 확대됩니다.",
                        List.of(new Effect("바이오", "0.03"), new Effect("기술", "0.02"))),
                new EventDefinition("construction-exoskeleton", 2, "초경량 외골격 슈트 현장 투입",
                        "건설 현장에 외골격 장비가 도입되면서 작업 속도가 오르고 건설과 에너지 수요가 늘어납니다.",
                        List.of(new Effect("건설", "0.03"), new Effect("에너지", "0.02"))),
                new EventDefinition("deep-sea-cable-cut", 3, "해저 통신 케이블 절단 사고",
                        "해저 케이블 일부가 손상되면서 단기적인 통신 지연과 에너지 관련 비용 변동이 발생했습니다.",
                        List.of(new Effect("기술", "-0.02"), new Effect("에너지", "0.015"))),
                new EventDefinition("space-hotel-promo", 3, "궤도 호텔 조기 예약 프로모션",
                        "신규 궤도 숙박 패키지가 공개되며 우주 관광 예약이 소폭 증가했습니다.",
                        List.of(new Effect("여행", "0.02"))),
                new EventDefinition("resource-asteroid-auction", 2, "소행성 채굴권 공개 입찰",
                        "주요 소행성 광구의 채굴권 입찰이 시작되며 자원과 건설, 방산 분야의 움직임이 활발해집니다.",
                        List.of(new Effect("자원", "0.03"), new Effect("건설", "0.02"), new Effect("방산", "0.015"))),
                new EventDefinition("entertainment-holo-tour", 2, "홀로그램 월드 투어 흥행",
                        "차세대 홀로그램 공연 기술이 호평을 받으며 엔터와 여행, 기술 섹터에 긍정적 영향을 줍니다.",
                        List.of(new Effect("엔터", "0.03"), new Effect("여행", "0.02"), new Effect("기술", "0.015"))),
                new EventDefinition("grid-battery-shortage", 3, "대용량 그리드 배터리 수급 차질",
                        "일부 거점의 에너지 저장 장치 출고가 늦어지며 에너지 부문에 단기 하방 압력이 생겼습니다.",
                        List.of(new Effect("에너지", "-0.025"))),
                new EventDefinition("xenolinguistics-breakthrough", 3, "외계 통신 프로토콜 해독 진전",
                        "외계 신호 해석 모델이 개선되며 외계 교류 부문에 대한 기대감이 높아졌습니다.",
                        List.of(new Effect("외계 교류", "0.025")))
        ));

        list.addAll(List.of(
                new EventDefinition("mkt-news-101", 1, "성간 항로 관세 협상 결렬",
                        "주요 행성 간 무역 협상이 난항을 겪으며 외계 교류와 여행, 자원 부문에 부담이 커지고 있습니다.",
                        List.of(new Effect("외계 교류", "-0.04"), new Effect("여행", "-0.025"), new Effect("자원", "-0.02"))),
                new EventDefinition("mkt-news-102", 1, "차세대 우주 추진체 시험 비행 성공",
                        "재사용 고출력 추진체 시험이 성공하며 기술과 방산, 에너지 부문에 강한 상승 모멘텀이 생겼습니다.",
                        List.of(new Effect("기술", "0.04"), new Effect("방산", "0.03"), new Effect("에너지", "0.025"))),
                new EventDefinition("mkt-evt-103", 2, "바이오 자동화 실험실 확대 도입",
                        "신약 스크리닝 자동화 설비가 늘어나며 바이오와 기술 부문의 효율 개선이 기대됩니다.",
                        List.of(new Effect("바이오", "0.03"), new Effect("기술", "0.02"))),
                new EventDefinition("mkt-evt-104", 2, "스마트 돔 도시 실증 단지 준공",
                        "친환경 밀폐형 거주 실증 단지가 완공되며 건설과 에너지, 여행 분야의 관심이 높아집니다.",
                        List.of(new Effect("건설", "0.03"), new Effect("에너지", "0.02"), new Effect("여행", "0.015"))),
                new EventDefinition("mkt-evt-105", 3, "위성 궤도 조정 연료 단가 상승",
                        "궤도 유지용 추진제 조달 비용이 오르며 방산과 외계 교류 부문에 소폭 비용 압력이 발생했습니다.",
                        List.of(new Effect("방산", "-0.02"), new Effect("외계 교류", "-0.015"))),
                new EventDefinition("mkt-evt-106", 3, "글로벌 음악 차트 신인 아티스트 돌풍",
                        "신규 콘텐츠 IP가 글로벌 인기를 끌며 엔터와 여행 부문에 긍정적 반응이 나타났습니다.",
                        List.of(new Effect("엔터", "0.025"), new Effect("여행", "0.015"))),
                new EventDefinition("mkt-evt-107", 2, "심해 광물 제련소 신규 라인 가동",
                        "희소 금속 정련 라인이 추가 가동되면서 자원과 건설 부문의 공급 여력이 확대됩니다.",
                        List.of(new Effect("자원", "0.03"), new Effect("건설", "0.02"))),
                new EventDefinition("mkt-evt-108", 2, "초고압 송전망 표준화 합의",
                        "광역 전력망 연계 규격이 통일되며 에너지와 기술 부문의 투자 집행이 빨라집니다.",
                        List.of(new Effect("에너지", "0.03"), new Effect("기술", "0.02"))),
                new EventDefinition("mkt-evt-109", 3, "임상 데이터 보안 감사 강화",
                        "의료 데이터 규제 기준이 강화되면서 단기적으로 바이오 부문의 일정 조정이 발생했습니다.",
                        List.of(new Effect("바이오", "-0.02"))),
                new EventDefinition("mkt-evt-110", 3, "초음속 여객기 시험 운항 재개",
                        "장거리 노선 시험 운항이 재개되며 여행과 엔터 부문에 완만한 회복세가 나타납니다.",
                        List.of(new Effect("여행", "0.02"), new Effect("엔터", "0.015"))),
                new EventDefinition("mkt-news-111", 1, "궤도 태양광 발전소 송전 오류",
                        "궤도 집광 설비 제어 오류로 전력 공급 차질 우려가 커지며 에너지와 기술, 건설 부문에 영향이 갑니다.",
                        List.of(new Effect("에너지", "-0.04"), new Effect("기술", "-0.025"), new Effect("건설", "-0.02"))),
                new EventDefinition("mkt-news-112", 1, "대규모 외계 문화 교류전 개막",
                        "다자간 문화·과학 교류전이 열리며 외계 교류와 엔터, 여행 부문에 활기가 돌고 있습니다.",
                        List.of(new Effect("외계 교류", "0.04"), new Effect("엔터", "0.03"), new Effect("여행", "0.025"))),
                new EventDefinition("mkt-evt-113", 2, "자율주행 물류 드론 상용 허가",
                        "도심 및 거점 간 무인 배송이 확대되며 기술과 건설, 자원 부문의 수요가 증가합니다.",
                        List.of(new Effect("기술", "0.03"), new Effect("건설", "0.02"), new Effect("자원", "0.015"))),
                new EventDefinition("mkt-evt-114", 2, "방위용 레이저 요격 모듈 실전 배치",
                        "차세대 방어 모듈 배치가 본격화되며 방산과 기술 부문에 수주 기대가 모입니다.",
                        List.of(new Effect("방산", "0.03"), new Effect("기술", "0.02"))),
                new EventDefinition("mkt-evt-115", 3, "해양 생태 보호 구역 임시 확대",
                        "일부 해역의 채취·운항 제한이 늘어나며 자원과 여행 부문에 엇갈린 반응이 나타났습니다.",
                        List.of(new Effect("자원", "-0.02"), new Effect("여행", "0.015"))),
                new EventDefinition("mkt-evt-116", 3, "가상 콘서트 플랫폼 동접 기록 경신",
                        "온라인 공연 트래픽이 급증하며 엔터와 기술 부문에 단기 호재로 작용했습니다.",
                        List.of(new Effect("엔터", "0.025"), new Effect("기술", "0.015"))),
                new EventDefinition("mkt-evt-117", 2, "재생 수소 저장 탱크 기술 돌파",
                        "고밀도 수소 저장 효율이 개선되며 에너지와 자원, 건설 부문의 관심이 높아집니다.",
                        List.of(new Effect("에너지", "0.03"), new Effect("자원", "0.02"), new Effect("건설", "0.015"))),
                new EventDefinition("mkt-evt-118", 2, "유전자 편집 치료제 후기 임상 진입",
                        "핵심 파이프라인이 후기 임상에 진입하며 바이오와 기술 부문에 기대감이 커집니다.",
                        List.of(new Effect("바이오", "0.03"), new Effect("기술", "0.02"))),
                new EventDefinition("mkt-evt-119", 3, "궤도 정거장 도킹 절차 표준 개정",
                        "도킹 안전 절차가 강화되며 외계 교류와 방산 부문의 운용 기준이 업데이트됐습니다.",
                        List.of(new Effect("외계 교류", "0.02"), new Effect("방산", "0.015"))),
                new EventDefinition("mkt-evt-120", 3, "원자재 해상 보험료 소폭 조정",
                        "선박 보험료율이 조정되면서 자원과 여행 부문에 단기 비용 변화가 반영됐습니다.",
                        List.of(new Effect("자원", "-0.015"), new Effect("여행", "-0.015")))
        ));

        list.addAll(List.of(
                new EventDefinition("mkt-news-121", 1, "글로벌 공급망 사이버 경보 발령",
                        "물류·제조 네트워크 보안 경보가 발령되며 기술과 건설, 자원 부문에 단기 긴장감이 감돕니다.",
                        List.of(new Effect("기술", "-0.035"), new Effect("건설", "-0.025"), new Effect("자원", "-0.02"))),
                new EventDefinition("mkt-news-122", 1, "신규 거주 행성 탐사 프로젝트 승인",
                        "장기 탐사 프로젝트가 승인되면서 건설과 자원과 외계 교류, 방산 분야가 주목받고 있습니다.",
                        List.of(new Effect("건설", "0.04"), new Effect("자원", "0.035"), new Effect("외계 교류", "0.03"), new Effect("방산", "0.02"))),
                new EventDefinition("mkt-evt-123", 2, "차세대 배터리 음극재 양산 돌입",
                        "신규 소재 양산 라인이 가동되며 에너지와 기술, 자원 부문의 움직임이 활발해집니다.",
                        List.of(new Effect("에너지", "0.03"), new Effect("기술", "0.02"), new Effect("자원", "0.015"))),
                new EventDefinition("mkt-evt-124", 2, "우주 테마 리조트 건설 착수",
                        "대형 복합 리조트 착공 소식에 여행과 건설, 엔터 부문에 긍정적 기대가 형성됩니다.",
                        List.of(new Effect("여행", "0.03"), new Effect("건설", "0.02"), new Effect("엔터", "0.02"))),
                new EventDefinition("mkt-evt-125", 3, "방산 부품 수출 심사 일정 지연",
                        "일부 수출 허가 심사가 늦어지며 방산 부문에 단기 숨고르기가 나타났습니다.",
                        List.of(new Effect("방산", "-0.02"))),
                new EventDefinition("mkt-evt-126", 3, "진단 키트 신속 승인 제도 도입",
                        "신속 진단 절차 간소화로 바이오 부문의 단기 매출 기대가 높아졌습니다.",
                        List.of(new Effect("바이오", "0.025"))),
                new EventDefinition("mkt-evt-127", 2, "고효율 지열 발전소 추가 건설",
                        "지열 발전 설비 확충이 추진되며 에너지와 건설, 자원 부문에 호재로 작용합니다.",
                        List.of(new Effect("에너지", "0.03"), new Effect("건설", "0.02"), new Effect("자원", "0.015"))),
                new EventDefinition("mkt-evt-128", 2, "성간 번역 AI 모델 고도화 발표",
                        "실시간 번역 정확도가 높아지며 외계 교류와 기술, 엔터 부문에 기대감이 커집니다.",
                        List.of(new Effect("외계 교류", "0.03"), new Effect("기술", "0.025"), new Effect("엔터", "0.015"))),
                new EventDefinition("mkt-evt-129", 3, "극지 관광 시즌 조기 개막",
                        "관측 여건이 개선되며 여행 부문의 조기 예약 수요가 늘었습니다.",
                        List.of(new Effect("여행", "0.025"))),
                new EventDefinition("mkt-evt-130", 3, "노후 설비 정기 점검 기간 연장",
                        "일부 생산 설비의 점검 일정이 늘어나며 건설과 에너지 부문에 소폭 영향이 생겼습니다.",
                        List.of(new Effect("건설", "-0.015"), new Effect("에너지", "-0.015"))),
                new EventDefinition("mkt-news-131", 1, "심우주 통신 중계 위성 궤도 이탈",
                        "중계 위성 자세 제어 이상으로 원거리 데이터 전송이 불안정해지며 외계 교류와 기술, 방산에 영향이 갑니다.",
                        List.of(new Effect("외계 교류", "-0.04"), new Effect("기술", "-0.03"), new Effect("방산", "-0.02"))),
                new EventDefinition("mkt-news-132", 1, "차세대 청정 에너지 대규모 투자 협약",
                        "다국적 청정 에너지 투자가 확정되며 에너지와 건설, 기술 부문에 강한 상승 동력이 생겼습니다.",
                        List.of(new Effect("에너지", "0.04"), new Effect("건설", "0.03"), new Effect("기술", "0.025"))),
                new EventDefinition("mkt-evt-133", 2, "스마트 팩토리 로봇 보급 확대",
                        "제조 라인 자동화 도입이 늘어나며 기술과 건설, 자원 부문의 수요가 증가합니다.",
                        List.of(new Effect("기술", "0.03"), new Effect("건설", "0.02"), new Effect("자원", "0.015"))),
                new EventDefinition("mkt-evt-134", 2, "글로벌 페스티벌 시즌 개막",
                        "대형 공연과 문화 행사가 이어지며 엔터와 여행 부문에 활기가 돕니다.",
                        List.of(new Effect("엔터", "0.03"), new Effect("여행", "0.025"))),
                new EventDefinition("mkt-evt-135", 3, "희귀 광물 정제 공정 효율 개선",
                        "회수율이 높아지며 자원과 기술 부문에 긍정적 신호가 나타났습니다.",
                        List.of(new Effect("자원", "0.025"), new Effect("기술", "0.015"))),
                new EventDefinition("mkt-evt-136", 3, "궤도 화물선 항로 혼잡 완화",
                        "대기 선박이 줄어들며 외계 교류와 여행 부문의 운송 흐름이 개선됐습니다.",
                        List.of(new Effect("외계 교류", "0.02"), new Effect("여행", "0.015"))),
                new EventDefinition("mkt-evt-137", 2, "차세대 백신 플랫폼 기술 이전",
                        "플랫폼 기술 계약이 체결되며 바이오와 기술 부문에 호재가 더해집니다.",
                        List.of(new Effect("바이오", "0.03"), new Effect("기술", "0.02"))),
                new EventDefinition("mkt-evt-138", 2, "방위 산업 공동 연구 센터 개소",
                        "공동 연구 거점이 출범하며 방산과 기술, 에너지 부문의 협력이 확대됩니다.",
                        List.of(new Effect("방산", "0.03"), new Effect("기술", "0.02"), new Effect("에너지", "0.015"))),
                new EventDefinition("mkt-evt-139", 3, "도시 재개발 인허가 절차 간소화",
                        "심의 절차가 빨라지며 건설과 자원 부문에 단기 기대감이 형성됐습니다.",
                        List.of(new Effect("건설", "0.025"), new Effect("자원", "0.015"))),
                new EventDefinition("mkt-evt-140", 3, "일부 콘텐츠 스트리밍 라이선스 만료",
                        "일부 작품 판권 종료로 엔터 부문에 단기 조정이 발생했습니다.",
                        List.of(new Effect("엔터", "-0.02")))
        ));

        list.addAll(List.of(
                new EventDefinition("mkt-news-141", 1, "초대형 소행성 근접 통과 경보",
                        "궤도 감시망이 근접 천체를 포착하며 방산과 기술, 에너지 부문에 긴급 대응 움직임이 일고 있습니다.",
                        List.of(new Effect("방산", "0.04"), new Effect("기술", "0.03"), new Effect("에너지", "0.025"))),
                new EventDefinition("mkt-news-142", 1, "전염성 변이 바이러스 지역 경보",
                        "특정 지역 방역 조치가 강화되며 바이오 부문에 관심이 쏠리고 여행과 엔터, 건설 부문에 부담이 생깁니다.",
                        List.of(new Effect("바이오", "0.035"), new Effect("여행", "-0.04"), new Effect("엔터", "-0.03"), new Effect("건설", "-0.02"))),
                new EventDefinition("mkt-evt-143", 2, "광학 센서 신제품 양산 시작",
                        "고정밀 센서 양산이 시작되며 기술과 방산, 외계 교류 부문에 긍정적 영향을 줍니다.",
                        List.of(new Effect("기술", "0.03"), new Effect("방산", "0.02"), new Effect("외계 교류", "0.02"))),
                new EventDefinition("mkt-evt-144", 2, "친환경 건설 자재 의무 비율 상향",
                        "저탄소 자재 기준이 강화되며 자원과 건설, 에너지 부문의 재편이 빨라집니다.",
                        List.of(new Effect("자원", "0.025"), new Effect("건설", "0.025"), new Effect("에너지", "0.015"))),
                new EventDefinition("mkt-evt-145", 3, "국제 항공 노선 증편 합의",
                        "주요 노선 운항 횟수가 늘어나며 여행과 엔터 부문에 호재로 작용했습니다.",
                        List.of(new Effect("여행", "0.025"), new Effect("엔터", "0.015"))),
                new EventDefinition("mkt-evt-146", 3, "전력 거래소 계절 요금제 개편",
                        "계절별 정산 기준이 바뀌며 에너지 부문에 소폭 변동성이 생겼습니다.",
                        List.of(new Effect("에너지", "-0.015"))),
                new EventDefinition("mkt-evt-147", 2, "맞춤형 세포 치료제 임상 진전",
                        "중간 임상 결과가 긍정적으로 나오며 바이오와 기술 부문에 매수세가 유입됩니다.",
                        List.of(new Effect("바이오", "0.03"), new Effect("기술", "0.02"))),
                new EventDefinition("mkt-evt-148", 2, "궤도 물류 허브 확장 공사 승인",
                        "화물 환승 기지 확장이 확정되며 건설과 외계 교류, 자원 부문에 기대감이 커집니다.",
                        List.of(new Effect("건설", "0.03"), new Effect("외계 교류", "0.025"), new Effect("자원", "0.02"))),
                new EventDefinition("mkt-evt-149", 3, "게임·영상 신작 사전 예약 호조",
                        "사전 예약 지표가 강세를 보이며 엔터와 기술 부문에 단기 호재가 됐습니다.",
                        List.of(new Effect("엔터", "0.025"), new Effect("기술", "0.015"))),
                new EventDefinition("mkt-evt-150", 3, "자원 탐사선 장비 업그레이드 완료",
                        "탐사 장비 성능 개선으로 자원과 방산 부문의 관측 범위가 넓어졌습니다.",
                        List.of(new Effect("자원", "0.02"), new Effect("방산", "0.015"))),
                new EventDefinition("mkt-news-151", 1, "성간 교역 결제망 시스템 장애",
                        "다자간 결제 네트워크 장애로 정산 지연이 발생하며 외계 교류와 기술, 여행 부문에 부담이 커졌습니다.",
                        List.of(new Effect("외계 교류", "-0.04"), new Effect("기술", "-0.03"), new Effect("여행", "-0.02"))),
                new EventDefinition("mkt-news-152", 1, "초전도 에너지 저장 상용화 선언",
                        "손실 없는 에너지 저장 기술이 상용 단계에 진입하며 에너지와 기술, 건설 부문에 강한 호재가 됐습니다.",
                        List.of(new Effect("에너지", "0.04"), new Effect("기술", "0.035"), new Effect("건설", "0.025"))),
                new EventDefinition("mkt-evt-153", 2, "신소재 방탄·방호 복합체 개발",
                        "경량 방호 소재 개발이 완료되며 방산과 자원, 건설 부문에 긍정적 영향을 줍니다.",
                        List.of(new Effect("방산", "0.03"), new Effect("자원", "0.02"), new Effect("건설", "0.015"))),
                new EventDefinition("mkt-evt-154", 2, "크루즈·레저 선단 신규 투입",
                        "신규 선박 투입으로 여행과 엔터 부문의 성수기 기대감이 높아집니다.",
                        List.of(new Effect("여행", "0.03"), new Effect("엔터", "0.02"))),
                new EventDefinition("mkt-evt-155", 3, "반도체 웨이퍼 수율 개선 보고",
                        "제조 수율 상승으로 기술과 에너지 부문에 단기 호재가 나타났습니다.",
                        List.of(new Effect("기술", "0.025"), new Effect("에너지", "0.015"))),
                new EventDefinition("mkt-evt-156", 3, "일부 건설 현장 안전 점검 일시 중단",
                        "안전 점검 조치로 일부 공정이 지연되며 건설과 자원에 소폭 부담이 생겼습니다.",
                        List.of(new Effect("건설", "-0.02"), new Effect("자원", "-0.015"))),
                new EventDefinition("mkt-evt-157", 2, "외계 생체 시료 분석 센터 확충",
                        "연구 인프라가 확충되면서 바이오와 외계 교류, 기술 부문의 연구가 탄력을 받습니다.",
                        List.of(new Effect("바이오", "0.03"), new Effect("외계 교류", "0.025"), new Effect("기술", "0.02"))),
                new EventDefinition("mkt-evt-158", 2, "통합 관제 시스템 고도화 계약 체결",
                        "대형 관제 사업 수주로 방산과 기술 부문에 긍정적 기대가 모입니다.",
                        List.of(new Effect("방산", "0.03"), new Effect("기술", "0.02"))),
                new EventDefinition("mkt-evt-159", 3, "단기 여가 패키지 프로모션 인기",
                        "맞춤형 여행 상품 반응이 좋으며 여행과 엔터 부문에 단기 상승 요인이 됐습니다.",
                        List.of(new Effect("여행", "0.02"), new Effect("엔터", "0.015"))),
                new EventDefinition("mkt-evt-160", 3, "전력 계통 예비율 안정화 발표",
                        "예비 전력 여력이 확보되며 에너지와 기술 부문에 안정감이 더해졌습니다.",
                        List.of(new Effect("에너지", "0.02"), new Effect("기술", "0.015"))),
                new EventDefinition("mkt-news-161", 1, "광산 지반 침하 사고 발생",
                        "주요 채굴 구역 사고로 자원 공급 차질이 우려되며 자원과 건설, 에너지 부문에 영향이 큽니다.",
                        List.of(new Effect("자원", "-0.04"), new Effect("건설", "-0.025"), new Effect("에너지", "-0.02"))),
                new EventDefinition("mkt-news-162", 1, "외계 문명과 공동 과학 기지 협약",
                        "공동 연구 기지 설립 합의가 이루어지며 외계 교류와 기술, 바이오, 건설 부문에 기대가 큽니다.",
                        List.of(new Effect("외계 교류", "0.04"), new Effect("기술", "0.035"), new Effect("바이오", "0.025"), new Effect("건설", "0.02"))),
                new EventDefinition("mkt-evt-163", 2, "차세대 엔터 IP 글로벌 동시 공개",
                        "대작 시리즈 동시 공개로 엔터와 기술, 여행 부문에 긍정적 파급력이 생깁니다.",
                        List.of(new Effect("엔터", "0.03"), new Effect("기술", "0.02"), new Effect("여행", "0.015"))),
                new EventDefinition("mkt-evt-164", 2, "무인 보급선 운용 체계 검증 완료",
                        "보급 자동화 검증이 끝나며 방산과 외계 교류, 에너지 부문에 호재가 됩니다.",
                        List.of(new Effect("방산", "0.03"), new Effect("외계 교류", "0.02"), new Effect("에너지", "0.015"))),
                new EventDefinition("mkt-evt-165", 3, "신재생 발전 설비 유지보수 수요 증가",
                        "설비 관리 수요가 늘어나며 에너지와 건설 부문에 단기 호재가 나타났습니다.",
                        List.of(new Effect("에너지", "0.02"), new Effect("건설", "0.015"))),
                new EventDefinition("mkt-evt-166", 3, "일부 노선 기상 악화로 지연 발생",
                        "기상 변수로 운항 일정이 조정되며 여행 부문에 단기 부담이 생겼습니다.",
                        List.of(new Effect("여행", "-0.02"))),
                new EventDefinition("mkt-evt-167", 2, "정밀 의료 로봇 병원 도입 확대",
                        "수술 및 재활 로봇 보급이 늘며 바이오와 기술 부문의 성장 기대가 커집니다.",
                        List.of(new Effect("바이오", "0.03"), new Effect("기술", "0.025"))),
                new EventDefinition("mkt-evt-168", 2, "대규모 인프라 채권 발행 성공",
                        "인프라 재원 조달이 순조롭게 마무리되며 건설과 자원과 에너지 부문에 활력이 돕니다.",
                        List.of(new Effect("건설", "0.03"), new Effect("자원", "0.025"), new Effect("에너지", "0.02"))),
                new EventDefinition("mkt-evt-169", 3, "차세대 통신 프로토콜 표준 채택",
                        "신규 통신 규격이 채택되며 기술과 외계 교류 부문에 긍정적 신호가 됐습니다.",
                        List.of(new Effect("기술", "0.025"), new Effect("외계 교류", "0.015"))),
                new EventDefinition("mkt-evt-170", 3, "공연장 좌석 점유율 회복세 뚜렷",
                        "오프라인 공연 관객이 늘어나며 엔터와 여행 부문에 단기 호재가 나타났습니다.",
                        List.of(new Effect("엔터", "0.02"), new Effect("여행", "0.015")))
        ));

        return List.copyOf(list);
    }

    private MarketEventCatalog() {
    }

    public static List<EventDefinition> all() {
        return EVENTS;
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

    private static BigDecimal findCategoryRate(EventDefinition event, String assetCategory) {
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