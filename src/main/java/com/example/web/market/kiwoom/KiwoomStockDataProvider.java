package com.example.web.market.kiwoom;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import com.example.web.market.MarketIndex;
import com.example.web.market.StockDataProvider;
import com.example.web.market.dto.DailyBar;
import com.example.web.market.dto.StockInfo;
import com.example.web.market.dto.StockQuote;
import com.example.web.market.kiwoom.dto.DailyChartResponse;
import com.example.web.market.kiwoom.dto.StockBasicResponse;
import com.example.web.market.kiwoom.dto.StockListResponse;

/**
 * 키움 REST API 기반 시세 공급자 (market.provider=kiwoom).
 *
 * 사용 TR
 *  - ka10099 종목정보 리스트   POST /api/dostk/stkinfo  { mrkt_tp: 0(코스피) / 10(코스닥) }
 *  - ka10001 주식기본정보요청  POST /api/dostk/stkinfo  { stk_cd }
 *  - ka10081 주식일봉차트조회  POST /api/dostk/chart    { stk_cd, base_dt, upd_stkpc_tp }
 *  - ka20006 업종일봉조회      POST /api/dostk/chart    { inds_cd, base_dt }
 *
 * ※ TR 코드·필드명은 키움 REST API 공식 가이드 기준으로 작성했지만,
 *   실제 키로 처음 붙일 때 응답을 로그로 찍어 필드명/단위(특히 지수 값)를 꼭 확인하세요.
 */
@Component
@ConditionalOnProperty(name = "market.provider", havingValue = "kiwoom")
public class KiwoomStockDataProvider implements StockDataProvider {

    private static final DateTimeFormatter YMD = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final KiwoomClient kiwoom;

    public KiwoomStockDataProvider(KiwoomClient kiwoom) {
        this.kiwoom = kiwoom;
    }

    @Override
    public String sourceName() {
        return "KIWOOM";
    }

    @Override
    public List<StockInfo> listStocks() {
        List<StockInfo> all = new ArrayList<>();
        all.addAll(listByMarket("0", "KOSPI"));
        all.addAll(listByMarket("10", "KOSDAQ"));
        return all;
    }

    private List<StockInfo> listByMarket(String marketType, String market) {
        StockListResponse res = kiwoom.post("/api/dostk/stkinfo", "ka10099",
                Map.of("mrkt_tp", marketType), StockListResponse.class);
        if (res.list() == null) return List.of();
        return res.list().stream()
                .map(i -> new StockInfo(i.code(), i.name(), market))
                .toList();
    }

    @Override
    public StockQuote getQuote(String code) {
        StockBasicResponse r = kiwoom.post("/api/dostk/stkinfo", "ka10001",
                Map.of("stk_cd", code), StockBasicResponse.class);

        double price = orZero(KiwoomNumbers.price(r.currentPrice()));
        double change = orZero(KiwoomNumbers.num(r.changeFromPrev()));
        Double prevClose = KiwoomNumbers.price(r.basePrice());
        if (prevClose == null) prevClose = price - change;

        return new StockQuote(code, r.stockName(), null, price, change,
                orZero(KiwoomNumbers.num(r.changeRate())),
                KiwoomNumbers.price(r.open()), KiwoomNumbers.price(r.high()), KiwoomNumbers.price(r.low()),
                KiwoomNumbers.count(r.volume()), prevClose, sourceName(), LocalDateTime.now());
    }

    @Override
    public List<DailyBar> getDailyBars(String code, int days) {
        DailyChartResponse res = kiwoom.post("/api/dostk/chart", "ka10081",
                Map.of("stk_cd", code, "base_dt", LocalDate.now().format(YMD), "upd_stkpc_tp", "1"),
                DailyChartResponse.class);
        return toBars(res, days);
    }

    @Override
    public List<DailyBar> getIndexDailyBars(MarketIndex index, int days) {
        DailyChartResponse res = kiwoom.post("/api/dostk/chart", "ka20006",
                Map.of("inds_cd", index.kiwoomCode(), "base_dt", LocalDate.now().format(YMD)),
                DailyChartResponse.class);
        return toBars(res, days);
    }

    /** 최신순으로 오는 행을 오래된 순 DailyBar 로 변환하고 최근 days 개만 */
    private List<DailyBar> toBars(DailyChartResponse res, int days) {
        if (res.rows() == null) return List.of();
        List<DailyBar> bars = new ArrayList<>();
        for (DailyChartResponse.Row row : res.rows()) {
            Double close = KiwoomNumbers.price(row.close());
            if (row.date() == null || close == null) continue;
            bars.add(new DailyBar(LocalDate.parse(row.date(), YMD),
                    KiwoomNumbers.price(row.open()), KiwoomNumbers.price(row.high()),
                    KiwoomNumbers.price(row.low()), close, KiwoomNumbers.count(row.volume())));
            if (bars.size() >= days) break;
        }
        Collections.reverse(bars);
        return bars;
    }

    private static double orZero(Double v) {
        return v == null ? 0 : v;
    }
}
