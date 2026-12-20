package com.example.web.market.mock;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import com.example.web.common.BusinessException;
import com.example.web.market.MarketIndex;
import com.example.web.market.StockDataProvider;
import com.example.web.market.dto.DailyBar;
import com.example.web.market.dto.StockInfo;
import com.example.web.market.dto.StockQuote;

/**
 * 키움 키 없이 화면을 개발하기 위한 모의 시세.
 * 현재가는 호출할 때마다 조금씩 움직여서 자동 갱신이 눈에 보이도록 했다.
 * (market.provider=mock 이거나 설정이 없을 때 사용)
 */
@Component
@ConditionalOnProperty(name = "market.provider", havingValue = "mock", matchIfMissing = true)
public class MockStockDataProvider implements StockDataProvider {

    private record MockStock(StockInfo info, double basePrice, double vol) {
    }

    private static final List<MockStock> STOCKS = List.of(
            stock("005930", "삼성전자", "KOSPI", 71_000, 0.018),
            stock("000660", "SK하이닉스", "KOSPI", 182_000, 0.025),
            stock("373220", "LG에너지솔루션", "KOSPI", 368_000, 0.022),
            stock("207940", "삼성바이오로직스", "KOSPI", 812_000, 0.018),
            stock("005380", "현대차", "KOSPI", 214_500, 0.017),
            stock("000270", "기아", "KOSPI", 98_700, 0.017),
            stock("068270", "셀트리온", "KOSPI", 176_300, 0.02),
            stock("035420", "NAVER", "KOSPI", 198_400, 0.02),
            stock("035720", "카카오", "KOSPI", 41_250, 0.022),
            stock("051910", "LG화학", "KOSPI", 318_000, 0.022),
            stock("006400", "삼성SDI", "KOSPI", 287_500, 0.024),
            stock("105560", "KB금융", "KOSPI", 86_400, 0.015),
            stock("055550", "신한지주", "KOSPI", 52_300, 0.015),
            stock("012330", "현대모비스", "KOSPI", 241_000, 0.016),
            stock("066570", "LG전자", "KOSPI", 92_100, 0.018),
            stock("017670", "SK텔레콤", "KOSPI", 53_800, 0.01),
            stock("028300", "HLB", "KOSDAQ", 63_400, 0.035),
            stock("247540", "에코프로비엠", "KOSDAQ", 152_600, 0.032),
            stock("086520", "에코프로", "KOSDAQ", 78_900, 0.034),
            stock("196170", "알테오젠", "KOSDAQ", 341_500, 0.03),
            stock("293490", "카카오게임즈", "KOSDAQ", 17_850, 0.025));

    private static MockStock stock(String code, String name, String market, double base, double vol) {
        return new MockStock(new StockInfo(code, name, market), base, vol);
    }

    /** 종목별 장중 상태 (현재가가 계속 움직이도록 메모리에 보관) */
    private static final class Intraday {
        double prevClose, open, high, low, price;
        long volume;
        long lastUpdate;
    }

    private final Map<String, Intraday> intraday = new ConcurrentHashMap<>();
    private final Random random = new Random();

    @Override
    public String sourceName() {
        return "MOCK";
    }

    @Override
    public List<StockInfo> listStocks() {
        return STOCKS.stream().map(MockStock::info).toList();
    }

    @Override
    public synchronized StockQuote getQuote(String code) {
        MockStock s = find(code);
        Intraday d = intraday.computeIfAbsent(code, k -> init(s));

        // 1초 이상 지났으면 가격을 한 번 움직인다 (±, 상하한가 30% 제한)
        long now = System.currentTimeMillis();
        if (now - d.lastUpdate >= 1000) {
            double next = d.price * (1 + random.nextGaussian() * s.vol() * 0.12);
            next = Math.clamp(next, d.prevClose * 0.7, d.prevClose * 1.3);
            d.price = MockData.roundToTick(next);
            d.high = Math.max(d.high, d.price);
            d.low = Math.min(d.low, d.price);
            d.volume += 1_000 + random.nextInt(30_000);
            d.lastUpdate = now;
        }

        double change = d.price - d.prevClose;
        double rate = Math.round(change / d.prevClose * 10_000) / 100.0;
        return new StockQuote(code, s.info().name(), s.info().market(), d.price, change, rate,
                d.open, d.high, d.low, d.volume, d.prevClose, sourceName(), LocalDateTime.now());
    }

    private Intraday init(MockStock s) {
        List<DailyBar> bars = getDailyBars(s.info().code(), 2);
        Intraday d = new Intraday();
        d.prevClose = bars.getLast().close();
        d.open = MockData.roundToTick(d.prevClose * (1 + random.nextGaussian() * s.vol() * 0.3));
        d.price = d.open;
        d.high = d.open;
        d.low = d.open;
        d.volume = 50_000 + random.nextInt(200_000);
        d.lastUpdate = System.currentTimeMillis();
        return d;
    }

    @Override
    public List<DailyBar> getDailyBars(String code, int days) {
        MockStock s = find(code);
        return MockData.candles(code, MockData.roundToTick(s.basePrice()), days, s.vol(), true);
    }

    @Override
    public List<DailyBar> getIndexDailyBars(MarketIndex index, int days) {
        double base = index == MarketIndex.KOSPI ? 2_684.35 : 758.12;
        double vol = index == MarketIndex.KOSPI ? 0.009 : 0.012;
        return MockData.candles(index.name(), base, days, vol, false);
    }

    private MockStock find(String code) {
        return STOCKS.stream().filter(s -> s.info().code().equals(code)).findFirst()
                .orElseThrow(() -> BusinessException.notFound("종목을 찾을 수 없습니다: " + code));
    }
}
