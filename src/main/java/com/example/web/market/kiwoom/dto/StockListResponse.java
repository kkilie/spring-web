package com.example.web.market.kiwoom.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/** ka10099 종목정보 리스트 응답 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record StockListResponse(
        List<Item> list,
        @JsonProperty("return_code") Integer returnCode,
        @JsonProperty("return_msg") String returnMsg
) implements KiwoomResponse {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Item(String code, String name, String marketCode, String marketName) {
    }
}
