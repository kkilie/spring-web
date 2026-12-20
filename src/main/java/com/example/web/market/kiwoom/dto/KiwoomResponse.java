package com.example.web.market.kiwoom.dto;

/** 키움 REST 응답 공통부: return_code(0 = 정상), return_msg */
public interface KiwoomResponse {
    Integer returnCode();
    String returnMsg();
}
