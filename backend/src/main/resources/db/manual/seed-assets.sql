-- Manual catalog seed for the DB initialization owner; never run by the application.
-- Source: frontend/src/data/stocks.ts at 68c691c07fd841863953efe4e4ae701756d6af9a.
-- Target: feature/db-schema at 9d0755d6aae2e85811328c241e0aec73e4873d4b.
-- Keep existing rows and DB-generated IDs. Add only symbols that are missing.
-- Change-rate columns keep their DB defaults; this does not define market-engine policy.

INSERT INTO assets (symbol, asset_name, category, initial_price)
SELECT catalog.symbol, catalog.asset_name, catalog.category, catalog.initial_price
FROM (
    SELECT 'CSME' AS symbol, '코스모 에너지' AS asset_name, '에너지' AS category, 84200 AS initial_price
    UNION ALL SELECT 'SLPW', '솔라 플레이 파워', '에너지', 41300
    UNION ALL SELECT 'FUSN', '핵융합 공사', '에너지', 128500
    UNION ALL SELECT 'HSGR', '헬리오스 성간전력망', '에너지', 73600
    UNION ALL SELECT 'NOVT', '노바 궤도변전', '에너지', 56400
    UNION ALL SELECT 'NEBA', '네뷸라 바이오', '바이오', 156000
    UNION ALL SELECT 'GNMD', '제노 메디컬', '바이오', 72400
    UNION ALL SELECT 'LMCT', '루멘 셀테라퓨틱스', '바이오', 91800
    UNION ALL SELECT 'MSBD', '마스 시드 바이오', '바이오', 48700
    UNION ALL SELECT 'CRVT', '크라이오비타 연구소', '바이오', 113200
    UNION ALL SELECT 'MTRM', '운석 광업', '자원', 23700
    UNION ALL SELECT 'ASTM', '아스테로이드 메탈', '자원', 58900
    UNION ALL SELECT 'CRYM', '크리스탈 채굴', '자원', 34600
    UNION ALL SELECT 'HYHV', '하이드로 하베스트', '자원', 42800
    UNION ALL SELECT 'XGRN', '제노그레인 푸드', '자원', 37500
    UNION ALL SELECT 'HLFR', '헬륨 프론티어', '자원', 96200
    UNION ALL SELECT 'AURA', '오로라 관광', '여행', 67800
    UNION ALL SELECT 'ORBT', '오비탈 항우정', '여행', 93200
    UNION ALL SELECT 'SDST', '스타더스트 여행', '여행', 45600
    UNION ALL SELECT 'SRRL', '스타레일 성간철도', '여행', 58600
    UNION ALL SELECT 'NBCR', '네뷸라 크루즈 라인', '여행', 82300
    UNION ALL SELECT 'CSAW', '코스모스 에어웨이즈', '여행', 104700
    UNION ALL SELECT 'ANDT', '안드로메다 교역', '외계 교류', 112300
    UNION ALL SELECT 'FSTC', '퍼스트 콘택트', '외계 교류', 76500
    UNION ALL SELECT 'XLNG', '제노 링구아 네트워크', '외계 교류', 68900
    UNION ALL SELECT 'ORCX', '오리온 문화교류원', '외계 교류', 94100
    UNION ALL SELECT 'STGW', '스텔라 게이트웨이', '외계 교류', 51700
    UNION ALL SELECT 'NOVA', '노바 건설', '건설', 38200
    UNION ALL SELECT 'LUNA', '루나 해비타트', '건설', 54800
    UNION ALL SELECT 'RDOM', '레드돔 콜로니', '건설', 69500
    UNION ALL SELECT 'OBFD', '오비탈 파운드리', '건설', 87200
    UNION ALL SELECT 'SGIF', '스타게이트 인프라', '건설', 43900
    UNION ALL SELECT 'AGDS', '이지스 디펜스', '방산', 62100
    UNION ALL SELECT 'OBSS', '오비탈 실드 시스템즈', '방산', 88400
    UNION ALL SELECT 'MARS', '마스 아스널', '방산', 47600
    UNION ALL SELECT 'CMST', '코스믹 스튜디오', '엔터', 53800
    UNION ALL SELECT 'SLMD', '스타라이트 미디어', '엔터', 39200
    UNION ALL SELECT 'ORLV', '오빗 라이브', '엔터', 71300
    UNION ALL SELECT 'QNTM', '퀀텀 코어', '기술', 184000
    UNION ALL SELECT 'CSAI', '코스믹 AI', '기술', 97600
    UNION ALL SELECT 'DWWN', '딥웨이브 네트웍스', '기술', 76300
    UNION ALL SELECT 'ATRB', '아틀라스 로보틱스', '기술', 112800
    UNION ALL SELECT 'PLNV', '펄서 내비게이션', '기술', 63700
    UNION ALL SELECT 'AGCY', '이지스 사이버시스템즈', '기술', 89400
    UNION ALL SELECT 'MTFG', '매터포지 3D', '기술', 52600
    UNION ALL SELECT 'SLNX', '스타렌즈 옵틱스', '기술', 131500
    UNION ALL SELECT 'GX100', '갤럭시 인덱스 ETF', 'ETF', 10207
    UNION ALL SELECT 'FTEC', '프런티어 테크 ETF', 'ETF', 14520
) AS catalog
WHERE NOT EXISTS (
    SELECT 1 FROM assets AS existing WHERE existing.symbol = catalog.symbol
);
