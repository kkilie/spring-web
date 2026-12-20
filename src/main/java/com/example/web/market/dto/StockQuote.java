package com.example.web.market.dto;

import java.time.LocalDateTime;

/** 현재가(시세) 응답 */
public record StockQuote(
        String code,
        String name,
        String market,
        double price,       // 현재가
        double change,      // 전일 대비 (+/-)
        double changeRate,  // 등락률 % (+/-)
        Double open,        // 시가
        Double high,        // 고가
        Double low,         // 저가
        Long volume,        // 거래량
        Double prevClose,   // 전일 종가
        String source,      // 데이터 출처 (MOCK / KIWOOM)
        LocalDateTime updatedAt
) {
    public StockQuote withMarket(String market) {
        return new StockQuote(code, name, market, price, change, changeRate, open, high, low, volume,
                prevClose, source, updatedAt);
    }
}
