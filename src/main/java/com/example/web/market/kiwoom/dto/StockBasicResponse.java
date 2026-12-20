package com.example.web.market.kiwoom.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * ka10001 주식기본정보요청 응답 (필요한 필드만).
 * 숫자가 "+70000", "-1500" 처럼 부호 붙은 문자열로 온다 → KiwoomNumbers 로 변환.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record StockBasicResponse(
        @JsonProperty("stk_cd") String stockCode,
        @JsonProperty("stk_nm") String stockName,
        @JsonProperty("cur_prc") String currentPrice,
        @JsonProperty("pred_pre") String changeFromPrev,
        @JsonProperty("flu_rt") String changeRate,
        @JsonProperty("trde_qty") String volume,
        @JsonProperty("open_pric") String open,
        @JsonProperty("high_pric") String high,
        @JsonProperty("low_pric") String low,
        @JsonProperty("base_pric") String basePrice, // 기준가 (= 전일 종가)
        @JsonProperty("return_code") Integer returnCode,
        @JsonProperty("return_msg") String returnMsg
) implements KiwoomResponse {
}
