package com.example.web.market.dto;

/** 종목 기본 정보 (검색용) */
public record StockInfo(
        String code,   // 종목코드 6자리 (예: 005930)
        String name,   // 종목명
        String market  // KOSPI / KOSDAQ
) {
}
