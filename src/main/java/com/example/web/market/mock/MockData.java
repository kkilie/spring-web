package com.example.web.market.mock;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import com.example.web.market.dto.DailyBar;

/** 모의 데이터 생성 유틸 (랜덤 워크) */
final class MockData {

    private MockData() {
    }

    /** 어제까지의 영업일(주말 제외) n개, 오래된 날짜부터 */
    static List<LocalDate> businessDaysUntilYesterday(int n) {
        List<LocalDate> days = new ArrayList<>();
        LocalDate d = LocalDate.now().minusDays(1);
        while (days.size() < n) {
            if (d.getDayOfWeek() != DayOfWeek.SATURDAY && d.getDayOfWeek() != DayOfWeek.SUNDAY) {
                days.add(d);
            }
            d = d.minusDays(1);
        }
        Collections.reverse(days);
        return days;
    }

    /**
     * 마지막 종가가 endClose 가 되도록 거꾸로 랜덤 워크를 만들어 OHLC 일봉 생성.
     * 같은 key 라면 같은 날에는 항상 같은 데이터가 나온다.
     */
    static List<DailyBar> candles(String key, double endClose, int n, double dailyVol, boolean stockTick) {
        Random r = new Random(key.hashCode() * 31L + LocalDate.now().toEpochDay());
        List<LocalDate> dates = businessDaysUntilYesterday(n);

        double[] close = new double[n];
        close[n - 1] = endClose;
        for (int i = n - 1; i > 0; i--) {
            close[i - 1] = close[i] / (1 + r.nextGaussian() * dailyVol);
        }

        List<DailyBar> bars = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            double prev = i == 0 ? close[0] * (1 - r.nextGaussian() * dailyVol) : close[i - 1];
            double open = prev * (1 + r.nextGaussian() * dailyVol * 0.3);
            double high = Math.max(open, close[i]) * (1 + Math.abs(r.nextGaussian()) * dailyVol * 0.5);
            double low = Math.min(open, close[i]) * (1 - Math.abs(r.nextGaussian()) * dailyVol * 0.5);
            long volume = stockTick ? (long) (200_000 + r.nextDouble() * 1_800_000) : (long) (300_000_000 + r.nextDouble() * 400_000_000);
            bars.add(new DailyBar(dates.get(i), fit(open, stockTick), fit(high, stockTick), fit(low, stockTick),
                    fit(close[i], stockTick), volume));
        }
        return bars;
    }

    /** 종가만 있는 데이터 (환율) */
    static List<DailyBar> closes(String key, double endClose, int n, double dailyVol) {
        Random r = new Random(key.hashCode() * 31L + LocalDate.now().toEpochDay());
        List<LocalDate> dates = businessDaysUntilYesterday(n);
        double[] close = new double[n];
        close[n - 1] = endClose;
        for (int i = n - 1; i > 0; i--) {
            close[i - 1] = close[i] / (1 + r.nextGaussian() * dailyVol);
        }
        List<DailyBar> bars = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            bars.add(DailyBar.closeOnly(dates.get(i), round2(close[i])));
        }
        return bars;
    }

    /** 주식은 호가단위로, 지수는 소수 둘째 자리로 맞춤 */
    static double fit(double v, boolean stockTick) {
        return stockTick ? roundToTick(v) : round2(v);
    }

    /** 한국거래소 호가가격단위 */
    static double roundToTick(double price) {
        int tick = price < 2_000 ? 1 : price < 5_000 ? 5 : price < 20_000 ? 10 : price < 50_000 ? 50
                : price < 200_000 ? 100 : price < 500_000 ? 500 : 1_000;
        return Math.round(price / tick) * (double) tick;
    }

    static double round2(double v) {
        return Math.round(v * 100) / 100.0;
    }
}
