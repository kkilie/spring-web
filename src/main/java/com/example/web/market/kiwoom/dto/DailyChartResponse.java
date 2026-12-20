package com.example.web.market.kiwoom.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * 일봉 차트 응답.
 * ka10081(주식일봉) → stk_dt_pole_chart_qry, ka20006(업종일봉) → inds_dt_pole_qry
 * 두 TR의 행 구조가 같아서 하나의 DTO로 받는다. (최신 날짜가 먼저 옴)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record DailyChartResponse(
        @JsonProperty("stk_dt_pole_chart_qry")
        @JsonAlias("inds_dt_pole_qry")
        List<Row> rows,
        @JsonProperty("return_code") Integer returnCode,
        @JsonProperty("return_msg") String returnMsg
) implements KiwoomResponse {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Row(
            @JsonProperty("dt") String date, // yyyyMMdd
            @JsonProperty("cur_prc") String close,
            @JsonProperty("open_pric") String open,
            @JsonProperty("high_pric") String high,
            @JsonProperty("low_pric") String low,
            @JsonProperty("trde_qty") String volume
    ) {
    }
}
