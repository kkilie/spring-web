package com.example.web.market;

import java.time.Duration;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;

import org.springframework.stereotype.Service;

import com.example.web.common.BusinessException;
import com.example.web.common.TtlCache;
import com.example.web.market.dto.ChartSeries;
import com.example.web.market.dto.DailyBar;
import com.example.web.market.dto.StockInfo;
import com.example.web.market.dto.StockQuote;

/**
 * 시세 서비스: 공급자(모의/키움, 환율) 호출 + 캐싱 + 화면용 데이터 조립.
 *
 * 캐시를 두는 이유: 화면이 10초마다 갱신하고 사용자가 여러 명이어도
 * 외부 API는 캐시 유효시간마다 최대 1번만 호출되도록 해서 호출 한도를 지킨다.
 */
@Service
public class MarketService {

    /** 대시보드 기본 표시 종목: HLB */
    private static final String FEATURED_STOCK = "028300";

    private final StockDataProvider stocks;
    private final FxProvider fx;

    private final TtlCache<String, List<StockInfo>> stockListCache = new TtlCache<>(Duration.ofHours(6));
    private final TtlCache<String, StockQuote> quoteCache = new TtlCache<>(Duration.ofSeconds(3));
    private final TtlCache<String, List<DailyBar>> chartCache = new TtlCache<>(Duration.ofMinutes(10));

    public MarketService(StockDataProvider stocks, FxProvider fx) {
        this.stocks = stocks;
        this.fx = fx;
    }

    public String stockSource() {
        return stocks.sourceName();
    }

    /** 종목명/코드 검색: 코드·이름 완전일치 → 이름 앞부분 일치 → 포함 순으로 최대 20개 */
    public List<StockInfo> search(String query) {
        String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        if (q.isEmpty()) return List.of();
        return allStocks().stream()
                .filter(s -> s.code().equals(q) || s.name().toLowerCase(Locale.ROOT).contains(q))
                .sorted(Comparator.comparingInt(s -> rank(s, q)))
                .limit(20)
                .toList();
    }

    private static int rank(StockInfo s, String q) {
        String name = s.name().toLowerCase(Locale.ROOT);
        if (s.code().equals(q) || name.equals(q)) return 0;
        if (name.startsWith(q)) return 1;
        return 2;
    }

    public StockQuote quote(String code) {
        StockInfo info = findStock(code);
        return quoteCache.get(code, c -> stocks.getQuote(c).withMarket(info.market()));
    }

    public List<DailyBar> daily(String code, int days) {
        findStock(code);
        return chartCache.get("STOCK:" + code + ":" + days, k -> stocks.getDailyBars(code, days));
    }

    /** 시장 동향: 코스피, 코스닥, 원/달러, 원/엔, HLB 일봉. 하나가 실패해도 나머지는 정상 반환 */
    public List<ChartSeries> overview(int days) {
        String featuredName = allStocks().stream().filter(s -> s.code().equals(FEATURED_STOCK))
                .map(StockInfo::name).findFirst().orElse("HLB");
        return List.of(
                series("KOSPI", MarketIndex.KOSPI.label(), "INDEX", "pt", stocks.sourceName(),
                        () -> chartCache.get("INDEX:KOSPI:" + days, k -> stocks.getIndexDailyBars(MarketIndex.KOSPI, days))),
                series("KOSDAQ", MarketIndex.KOSDAQ.label(), "INDEX", "pt", stocks.sourceName(),
                        () -> chartCache.get("INDEX:KOSDAQ:" + days, k -> stocks.getIndexDailyBars(MarketIndex.KOSDAQ, days))),
                series("USDKRW", FxCurrency.USD.label(), "FX", "원", fx.sourceName(),
                        () -> chartCache.get("FX:USD:" + days, k -> fx.getDailyRates(FxCurrency.USD, days))),
                series("JPYKRW", FxCurrency.JPY.label(), "FX", "원", fx.sourceName(),
                        () -> chartCache.get("FX:JPY:" + days, k -> fx.getDailyRates(FxCurrency.JPY, days))),
                series("STOCK:" + FEATURED_STOCK, featuredName, "STOCK", "원", stocks.sourceName(),
                        () -> daily(FEATURED_STOCK, days)));
    }

    private static ChartSeries series(String key, String name, String type, String unit, String source,
                                      Supplier<List<DailyBar>> loader) {
        try {
            return ChartSeries.of(key, name, type, unit, source, loader.get());
        } catch (RuntimeException e) {
            return ChartSeries.error(key, name, type, unit, source, e.getMessage());
        }
    }

    private List<StockInfo> allStocks() {
        return stockListCache.get("ALL", k -> stocks.listStocks());
    }

    private StockInfo findStock(String code) {
        return allStocks().stream().filter(s -> s.code().equals(code)).findFirst()
                .orElseThrow(() -> BusinessException.notFound("종목을 찾을 수 없습니다: " + code));
    }
}
