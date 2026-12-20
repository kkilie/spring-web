package com.example.web.market;

/** 원화 대비 환율 통화. unit: 몇 단위 기준으로 표시할지 (엔화는 관례상 100엔당 원) */
public enum FxCurrency {
    USD("원/달러", 1),
    JPY("원/엔 (100엔)", 100);

    private final String label;
    private final int unit;

    FxCurrency(String label, int unit) {
        this.label = label;
        this.unit = unit;
    }

    public String label() { return label; }
    public int unit() { return unit; }
}
