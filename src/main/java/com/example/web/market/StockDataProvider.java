package com.example.web.market;

import java.util.List;

import com.example.web.market.dto.DailyBar;
import com.example.web.market.dto.StockInfo;
import com.example.web.market.dto.StockQuote;

/**
 * 시세 데이터 공급자 인터페이스.
 * 구현체: MockStockDataProvider(기본), KiwoomStockDataProvider(market.provider=kiwoom)
 * → 서비스/컨트롤러는 이 인터페이스만 알기 때문에, 공급자를 바꿔도 다른 코드는 그대로다.
 */
public interface StockDataProvider {

    String sourceName();

    /** 전체 종목 목록 (종목명 검색용) */
    List<StockInfo> listStocks();

    /** 현재가 */
    StockQuote getQuote(String code);

    /** 종목 일봉 (오래된 날짜 → 최신 순) */
    List<DailyBar> getDailyBars(String code, int days);

    /** 지수 일봉 (오래된 날짜 → 최신 순) */
    List<DailyBar> getIndexDailyBars(MarketIndex index, int days);
}
