package com.example.web.market.fx;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.example.web.common.BusinessException;
import com.example.web.market.FxCurrency;
import com.example.web.market.FxProvider;
import com.example.web.market.dto.DailyBar;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Frankfurter API (https://frankfurter.dev): 유럽중앙은행(ECB) 기준환율, 무료, 키 불필요.
 * 영업일 하루 한 번 갱신되는 기준환율이라 일봉(종가) 차트용으로 적합하다.
 * 호출 예) GET https://api.frankfurter.dev/v1/2026-09-01..2026-12-20?from=USD&to=KRW
 */
@Component
@ConditionalOnProperty(name = "market.fx-provider", havingValue = "frankfurter", matchIfMissing = true)
public class FrankfurterFxProvider implements FxProvider {

    @JsonIgnoreProperties(ignoreUnknown = true)
    record TimeSeriesResponse(String base, Map<String, Map<String, Double>> rates) {
    }

    private final RestClient client = RestClient.create("https://api.frankfurter.dev/v1");

    @Override
    public String sourceName() {
        return "FRANKFURTER";
    }

    @Override
    public List<DailyBar> getDailyRates(FxCurrency currency, int days) {
        LocalDate end = LocalDate.now();
        LocalDate start = end.minusDays(days * 7L / 5 + 14); // 주말/휴일 감안해 넉넉히
        TimeSeriesResponse res;
        try {
            res = client.get()
                    .uri("/{start}..{end}?from={from}&to=KRW", start, end, currency.name())
                    .retrieve()
                    .body(TimeSeriesResponse.class);
        } catch (RestClientException e) {
            throw BusinessException.badGateway("환율 API 호출 실패: " + e.getMessage());
        }
        if (res == null || res.rates() == null) {
            throw BusinessException.badGateway("환율 API 응답이 비어 있습니다.");
        }

        List<DailyBar> bars = new TreeMap<>(res.rates()).entrySet().stream() // 날짜순 정렬
                .filter(e -> e.getValue().get("KRW") != null)
                .map(e -> DailyBar.closeOnly(LocalDate.parse(e.getKey()),
                        Math.round(e.getValue().get("KRW") * currency.unit() * 100) / 100.0))
                .toList();
        return bars.size() > days ? bars.subList(bars.size() - days, bars.size()) : bars;
    }
}
