package com.sw.investmentgame.market;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;

public final class MarketCalculator {

    private MarketCalculator() {
    }

    public record Quote(String assetId, Long previousPrice, BigDecimal minChangeRate, BigDecimal maxChangeRate) {
    }

    public record Input(Integer algorithmVersion, Long seed, Integer month, List<Quote> assets) {
    }

    public record Output(int algorithmVersion, int month, Map<String, Long> prices) {
    }

    public static Output calculate(Input input) {
        if (input == null || !Integer.valueOf(1).equals(input.algorithmVersion()) || input.seed() == null
                || input.month() == null || input.month() < 2 || input.month() > 12
                || input.assets() == null || input.assets().isEmpty()) {
            throw new IllegalArgumentException("버전 1, 시드, 2~12월과 종목 입력이 필요합니다.");
        }
        Map<String, Long> prices = new LinkedHashMap<>();
        try {
            for (Quote quote : input.assets()) {
                if (quote == null || quote.assetId() == null || quote.assetId().isBlank()
                        || quote.previousPrice() == null || quote.previousPrice() <= 0
                        || quote.minChangeRate() == null || quote.maxChangeRate() == null) {
                    throw new IllegalArgumentException("종목 입력이 올바르지 않습니다.");
                }
                int min = quote.minChangeRate().movePointRight(2).intValueExact();
                int max = quote.maxChangeRate().movePointRight(2).intValueExact();
                if (min < -10000 || max > 99999 || min > max || prices.containsKey(quote.assetId())) {
                    throw new IllegalArgumentException("변동률 범위 또는 종목 ID가 올바르지 않습니다.");
                }
                byte[] id = quote.assetId().getBytes(StandardCharsets.UTF_8);
                byte[] data = ByteBuffer.allocate(32 + id.length)
                        .putLong(input.seed()).putInt(input.month()).putLong(quote.previousPrice())
                        .putInt(min).putInt(max).putInt(id.length).put(id).array();
                long randomSeed = ByteBuffer.wrap(MessageDigest.getInstance("SHA-256").digest(data)).getLong();
                int basisPoints = new SplittableRandom(randomSeed).nextInt(min, max + 1);
                long price = BigDecimal.valueOf(quote.previousPrice())
                        .multiply(BigDecimal.valueOf(10000L + basisPoints))
                        .divide(BigDecimal.valueOf(10000), 0, RoundingMode.HALF_UP)
                        .max(BigDecimal.ONE).longValueExact();
                prices.put(quote.assetId(), price);
            }
        } catch (ArithmeticException exception) {
            throw new IllegalArgumentException("변동률 소수 자릿수 또는 가격 범위를 확인해 주세요.");
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
        return new Output(1, input.month(), Map.copyOf(prices));
    }
}
