package com.example.web.market.kiwoom.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/** POST /oauth2/token 응답 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record TokenResponse(
        String token,
        @JsonProperty("token_type") String tokenType,
        @JsonProperty("expires_dt") String expiresDt, // yyyyMMddHHmmss
        @JsonProperty("return_code") Integer returnCode,
        @JsonProperty("return_msg") String returnMsg
) implements KiwoomResponse {
}
