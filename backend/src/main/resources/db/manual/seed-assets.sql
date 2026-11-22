-- Manual catalog seed for the DB initialization owner; never run by the application.
-- Source: frontend/src/data/stocks.ts at 68c691c07fd841863953efe4e4ae701756d6af9a.
-- Target: feature/db-schema at 9d0755d6aae2e85811328c241e0aec73e4873d4b.
-- Keep existing rows and DB-generated IDs. Add only symbols that are missing.

INSERT INTO assets (symbol, asset_name, category, initial_price, min_change_rate, max_change_rate)
SELECT catalog.symbol, catalog.asset_name, catalog.category, catalog.initial_price, catalog.min_change_rate, catalog.max_change_rate
FROM (
    SELECT 'CSME' AS symbol, '코스모 에너지' AS asset_name, '에너지' AS category, 84200 AS initial_price, -10.00 AS min_change_rate, 13.00 AS max_change_rate
    UNION ALL SELECT 'SLPW', '솔라 플레어 파워', '에너지', 41300, -12.00, 15.00
    UNION ALL SELECT 'FUSN', '핵융합 공사', '에너지', 128500, -11.00, 14.00
    UNION ALL SELECT 'HSGR', '헬리오스 성간전력망', '에너지', 73600, -10.50, 13.50
    UNION ALL SELECT 'NOVT', '노바 궤도발전', '에너지', 56400, -13.00, 16.00
    UNION ALL SELECT 'NEBA', '네뷸라 바이오', '바이오', 156000, -18.00, 22.00
    UNION ALL SELECT 'GNMD', '제노 메디컬', '바이오', 72400, -20.00, 25.00
    UNION ALL SELECT 'LMCT', '루멘 테라퓨틱스', '바이오', 91800, -19.00, 24.00
    UNION ALL SELECT 'MSBD', '마스 시드 바이오', '바이오', 48700, -22.00, 28.00
    UNION ALL SELECT 'CRVT', '크라이오비타 연구소', '바이오', 113200, -18.50, 23.00
    UNION ALL SELECT 'MTRM', '운석 광업', '자원', 23700, -16.00, 19.00
    UNION ALL SELECT 'ASTM', '아스테로이드 메탈', '자원', 58900, -14.00, 17.00
    UNION ALL SELECT 'CRYM', '크리스탈 채굴', '자원', 34600, -15.00, 18.00
    UNION ALL SELECT 'HYHV', '하이드로 하베스트', '자원', 42800, -13.00, 16.00
    UNION ALL SELECT 'XGRN', '제노그레인 농장', '자원', 37500, -13.50, 16.50
    UNION ALL SELECT 'HLFR', '헬륨 프론티어', '자원', 96200, -14.50, 17.50
    UNION ALL SELECT 'AURA', '오로라 관광', '여행', 67800, -10.00, 12.50
    UNION ALL SELECT 'ORBT', '오비탈 크루즈', '여행', 93200, -11.00, 13.50
    UNION ALL SELECT 'SDST', '스타더스트 여행', '여행', 45600, -11.50, 14.00
    UNION ALL SELECT 'SRRL', '스타레일 성간철도', '여행', 58600, -9.00, 11.50
    UNION ALL SELECT 'NBCR', '네뷸라 크루즈 라인', '여행', 82300, -10.50, 13.00
    UNION ALL SELECT 'CSAW', '코스모스 에어웨이즈', '여행', 104700, -12.00, 14.50
    UNION ALL SELECT 'ANDT', '안드로메다 교역', '세계 교류', 112300, -11.00, 14.00
    UNION ALL SELECT 'FSTC', '퍼스트 컨택트', '세계 교류', 76500, -13.00, 16.00
    UNION ALL SELECT 'XLNG', '제노 링구아 네트워크', '세계 교류', 68900, -10.00, 13.00
    UNION ALL SELECT 'ORCX', '오리온 문화교류원', '세계 교류', 94100, -9.50, 12.00
    UNION ALL SELECT 'STGW', '스텔라 게이트웨이', '세계 교류', 51700, -12.00, 15.00
    UNION ALL SELECT 'NOVA', '노바 건설', '건설', 38200, -9.50, 12.00
    UNION ALL SELECT 'LUNA', '루나 해비타트', '건설', 54800, -10.50, 13.00
    UNION ALL SELECT 'RDOM', '레드돔 콜로니', '건설', 69500, -11.50, 14.00
    UNION ALL SELECT 'OBFD', '오비탈 파운드리', '건설', 87200, -10.00, 12.50
    UNION ALL SELECT 'SGIF', '스타게이트 인프라', '건설', 43900, -9.00, 11.50
    UNION ALL SELECT 'AGDS', '이지스 디펜스', '방산', 62100, -11.00, 14.00
    UNION ALL SELECT 'OBSS', '오비탈 실드 시스템즈', '방산', 88400, -10.50, 13.50
    UNION ALL SELECT 'MARS', '마스 암스', '방산', 47600, -12.50, 15.50
    UNION ALL SELECT 'CMST', '코스믹 스튜디오', '엔터', 53800, -12.00, 15.00
    UNION ALL SELECT 'SLMD', '스텔라이트 미디어', '엔터', 39200, -11.00, 14.00
    UNION ALL SELECT 'ORLV', '오빗 라이브', '엔터', 71300, -10.50, 13.50
    UNION ALL SELECT 'QNTM', '퀀텀 코어', '기술', 184000, -17.00, 22.00
    UNION ALL SELECT 'CSAI', '코스믹 AI', '기술', 97600, -16.00, 21.00
    UNION ALL SELECT 'DWWN', '딥웨이브 스트릭스', '기술', 76300, -15.00, 19.00
    UNION ALL SELECT 'ATRB', '아틀라스 로보틱스', '기술', 112800, -14.50, 18.50
    UNION ALL SELECT 'PLNV', '펄서 내비게이션', '기술', 63700, -14.00, 18.00
    UNION ALL SELECT 'AGCY', '이지스 사이버시스템즈', '기술', 89400, -14.00, 18.00
    UNION ALL SELECT 'MTFG', '매터포지 3D', '기술', 52600, -16.50, 20.50
    UNION ALL SELECT 'SLNX', '스텔라즈 옵틱스', '기술', 131500, -15.50, 19.50
    UNION ALL SELECT 'GX100', '갤럭시 인덱스 ETF', 'ETF', 10207, -5.00, 7.00
    UNION ALL SELECT 'FTEC', '프런티어 테크 ETF', 'ETF', 14520, -6.00, 8.50
) AS catalog
WHERE NOT EXISTS (
    SELECT 1 FROM assets AS existing WHERE existing.symbol = catalog.symbol
);

UPDATE assets AS target
JOIN (
    SELECT 'CSME' AS symbol, -10.00 AS min_change_rate, 13.00 AS max_change_rate
    UNION ALL SELECT 'SLPW', -12.00, 15.00
    UNION ALL SELECT 'FUSN', -11.00, 14.00
    UNION ALL SELECT 'HSGR', -10.50, 13.50
    UNION ALL SELECT 'NOVT', -13.00, 16.00
    UNION ALL SELECT 'NEBA', -18.00, 22.00
    UNION ALL SELECT 'GNMD', -20.00, 25.00
    UNION ALL SELECT 'LMCT', -19.00, 24.00
    UNION ALL SELECT 'MSBD', -22.00, 28.00
    UNION ALL SELECT 'CRVT', -18.50, 23.00
    UNION ALL SELECT 'MTRM', -16.00, 19.00
    UNION ALL SELECT 'ASTM', -14.00, 17.00
    UNION ALL SELECT 'CRYM', -15.00, 18.00
    UNION ALL SELECT 'HYHV', -13.00, 16.00
    UNION ALL SELECT 'XGRN', -13.50, 16.50
    UNION ALL SELECT 'HLFR', -14.50, 17.50
    UNION ALL SELECT 'AURA', -10.00, 12.50
    UNION ALL SELECT 'ORBT', -11.00, 13.50
    UNION ALL SELECT 'SDST', -11.50, 14.00
    UNION ALL SELECT 'SRRL', -9.00, 11.50
    UNION ALL SELECT 'NBCR', -10.50, 13.00
    UNION ALL SELECT 'CSAW', -12.00, 14.50
    UNION ALL SELECT 'ANDT', -11.00, 14.00
    UNION ALL SELECT 'FSTC', -13.00, 16.00
    UNION ALL SELECT 'XLNG', -10.00, 13.00
    UNION ALL SELECT 'ORCX', -9.50, 12.00
    UNION ALL SELECT 'STGW', -12.00, 15.00
    UNION ALL SELECT 'NOVA', -9.50, 12.00
    UNION ALL SELECT 'LUNA', -10.50, 13.00
    UNION ALL SELECT 'RDOM', -11.50, 14.00
    UNION ALL SELECT 'OBFD', -10.00, 12.50
    UNION ALL SELECT 'SGIF', -9.00, 11.50
    UNION ALL SELECT 'AGDS', -11.00, 14.00
    UNION ALL SELECT 'OBSS', -10.50, 13.50
    UNION ALL SELECT 'MARS', -12.50, 15.50
    UNION ALL SELECT 'CMST', -12.00, 15.00
    UNION ALL SELECT 'SLMD', -11.00, 14.00
    UNION ALL SELECT 'ORLV', -10.50, 13.50
    UNION ALL SELECT 'QNTM', -17.00, 22.00
    UNION ALL SELECT 'CSAI', -16.00, 21.00
    UNION ALL SELECT 'DWWN', -15.00, 19.00
    UNION ALL SELECT 'ATRB', -14.50, 18.50
    UNION ALL SELECT 'PLNV', -14.00, 18.00
    UNION ALL SELECT 'AGCY', -14.00, 18.00
    UNION ALL SELECT 'MTFG', -16.50, 20.50
    UNION ALL SELECT 'SLNX', -15.50, 19.50
    UNION ALL SELECT 'GX100', -5.00, 7.00
    UNION ALL SELECT 'FTEC', -6.00, 8.50
) AS rates ON target.symbol = rates.symbol
SET target.min_change_rate = rates.min_change_rate,
    target.max_change_rate = rates.max_change_rate;