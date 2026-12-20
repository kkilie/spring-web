package com.example.web.market.dto;

import java.time.LocalDate;

/**
 * 일봉 한 개. 환율처럼 종가만 있는 데이터는 open/high/low/volume 이 null.
 */
public record DailyBar(
        LocalDate date,
        Double open,
        Double high,
        Double low,
        double close,
        Long volume
) {
    public static DailyBar closeOnly(LocalDate date, double close) {
        return new DailyBar(date, null, null, null, close, null);
    }
}
