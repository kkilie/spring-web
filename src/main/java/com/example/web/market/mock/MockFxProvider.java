package com.example.web.market.mock;

import java.util.List;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import com.example.web.market.FxCurrency;
import com.example.web.market.FxProvider;
import com.example.web.market.dto.DailyBar;

/** 인터넷 없이 개발할 때 쓰는 모의 환율 (market.fx-provider=mock) */
@Component
@ConditionalOnProperty(name = "market.fx-provider", havingValue = "mock")
public class MockFxProvider implements FxProvider {

    @Override
    public String sourceName() {
        return "MOCK";
    }

    @Override
    public List<DailyBar> getDailyRates(FxCurrency currency, int days) {
        double base = currency == FxCurrency.USD ? 1_320.5 : 880.2;
        return MockData.closes("FX-" + currency.name(), base, days, 0.004);
    }
}
