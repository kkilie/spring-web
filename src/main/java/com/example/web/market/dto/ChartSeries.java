package com.example.web.market.dto;

import java.util.List;

/**
 * 시장 동향 차트 1개 (코스피, 코스닥, 환율, 종목).
 * 하나가 실패해도 나머지는 보여줄 수 있도록 error 필드를 따로 둔다.
 */
public record ChartSeries(
        String key,        // KOSPI, KOSDAQ, USDKRW, JPYKRW, STOCK:028300
        String name,       // 화면 표시 이름
        String type,       // INDEX / FX / STOCK
        String unit,       // pt / 원
        String source,     // MOCK / KIWOOM / FRANKFURTER
        List<DailyBar> bars,
        Double last,       // 마지막 종가
        Double change,     // 직전 일 대비
        Double changeRate, // 직전 일 대비 %
        String error       // 실패 시 메시지 (성공이면 null)
) {
    public static ChartSeries of(String key, String name, String type, String unit, String source,
                                 List<DailyBar> bars) {
        if (bars.isEmpty()) {
            return error(key, name, type, unit, source, "데이터가 없습니다.");
        }
        double last = bars.getLast().close();
        Double change = null;
        Double rate = null;
        if (bars.size() >= 2) {
            double prev = bars.get(bars.size() - 2).close();
            change = round2(last - prev);
            rate = prev == 0 ? null : round2((last - prev) / prev * 100);
        }
        return new ChartSeries(key, name, type, unit, source, bars, last, change, rate, null);
    }

    public static ChartSeries error(String key, String name, String type, String unit, String source,
                                    String message) {
        return new ChartSeries(key, name, type, unit, source, List.of(), null, null, null, message);
    }

    private static double round2(double v) {
        return Math.round(v * 100) / 100.0;
    }
}
