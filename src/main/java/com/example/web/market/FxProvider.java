package com.example.web.market;

import java.util.List;

import com.example.web.market.dto.DailyBar;

/** 환율 공급자. 구현체: FrankfurterFxProvider(기본), MockFxProvider(market.fx-provider=mock) */
public interface FxProvider {

    String sourceName();

    /** 일별 환율 (원화 기준, 오래된 날짜 → 최신 순, 종가만) */
    List<DailyBar> getDailyRates(FxCurrency currency, int days);
}
