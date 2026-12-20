package com.example.web.market;

/** 지수 종류. kiwoomCode 는 키움 업종코드 (001: 코스피 종합, 101: 코스닥 종합) */
public enum MarketIndex {
    KOSPI("001", "코스피"),
    KOSDAQ("101", "코스닥");

    private final String kiwoomCode;
    private final String label;

    MarketIndex(String kiwoomCode, String label) {
        this.kiwoomCode = kiwoomCode;
        this.label = label;
    }

    public String kiwoomCode() { return kiwoomCode; }
    public String label() { return label; }
}
