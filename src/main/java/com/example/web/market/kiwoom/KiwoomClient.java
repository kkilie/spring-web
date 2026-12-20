package com.example.web.market.kiwoom;

import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.example.web.common.BusinessException;
import com.example.web.market.kiwoom.dto.KiwoomResponse;

/**
 * 키움 REST 공통 호출부. 모든 TR이 여기를 통과한다.
 *  - 공통 헤더: authorization, api-id(TR코드), cont-yn, next-key
 *  - 공통 응답: return_code 검사 → 0이 아니면 예외
 *  - 호출 간격 제한 (초당 호출 한도 대비)
 */
@Component
@ConditionalOnProperty(name = "market.provider", havingValue = "kiwoom")
public class KiwoomClient {

    private static final long MIN_INTERVAL_MS = 250; // 초당 최대 4회

    private final RestClient client;
    private final KiwoomTokenManager tokenManager;
    private long lastCallAt;

    public KiwoomClient(@Value("${kiwoom.base-url}") String baseUrl, KiwoomTokenManager tokenManager) {
        this.client = RestClient.create(baseUrl);
        this.tokenManager = tokenManager;
    }

    /**
     * @param path   업무 분류 URL (예: /api/dostk/stkinfo)
     * @param apiId  TR 코드 (예: ka10001)
     * @param body   TR별 요청 데이터
     * @param type   TR별 응답 DTO
     */
    public <T extends KiwoomResponse> T post(String path, String apiId, Map<String, ?> body, Class<T> type) {
        throttle();
        T res;
        try {
            res = client.post().uri(path)
                    .contentType(KiwoomTokenManager.JSON_UTF8)
                    .header("authorization", "Bearer " + tokenManager.getToken())
                    .header("api-id", apiId)
                    .header("cont-yn", "N")
                    .header("next-key", "")
                    .body(body)
                    .retrieve()
                    .body(type);
        } catch (RestClientException e) {
            tokenManager.invalidate(); // 인증 오류일 수 있으니 다음엔 토큰을 새로 받는다
            throw BusinessException.badGateway("키움 API 호출 실패(" + apiId + "): " + e.getMessage());
        }
        if (res == null) {
            throw BusinessException.badGateway("키움 API 응답이 비어 있습니다(" + apiId + ")");
        }
        if (res.returnCode() != null && res.returnCode() != 0) {
            throw BusinessException.badGateway("키움 API 오류(" + apiId + "): " + res.returnMsg());
        }
        return res;
    }

    private synchronized void throttle() {
        long wait = lastCallAt + MIN_INTERVAL_MS - System.currentTimeMillis();
        if (wait > 0) {
            try {
                Thread.sleep(wait);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        lastCallAt = System.currentTimeMillis();
    }
}
