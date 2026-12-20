package com.example.web.market.kiwoom;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.example.web.common.BusinessException;
import com.example.web.market.kiwoom.dto.TokenResponse;

/**
 * 접근토큰 발급/보관. 만료 5분 전이면 자동으로 다시 발급받는다.
 * POST {base-url}/oauth2/token  { grant_type, appkey, secretkey }
 */
@Component
@ConditionalOnProperty(name = "market.provider", havingValue = "kiwoom")
public class KiwoomTokenManager {

    static final MediaType JSON_UTF8 = MediaType.parseMediaType("application/json;charset=UTF-8");
    private static final DateTimeFormatter EXPIRES = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final RestClient client;
    private final String appKey;
    private final String secretKey;

    private String token;
    private LocalDateTime expiresAt;

    public KiwoomTokenManager(@Value("${kiwoom.base-url}") String baseUrl,
                              @Value("${kiwoom.app-key}") String appKey,
                              @Value("${kiwoom.secret-key}") String secretKey) {
        if (appKey.isBlank() || secretKey.isBlank()) {
            throw new IllegalStateException(
                    "market.provider=kiwoom 인데 KIWOOM_APP_KEY / KIWOOM_SECRET_KEY 환경변수가 비어 있습니다.");
        }
        this.client = RestClient.create(baseUrl);
        this.appKey = appKey;
        this.secretKey = secretKey;
    }

    public synchronized String getToken() {
        if (token == null || LocalDateTime.now().isAfter(expiresAt.minusMinutes(5))) {
            issue();
        }
        return token;
    }

    /** 토큰 만료 오류를 받았을 때 호출 → 다음 요청에서 새로 발급 */
    public synchronized void invalidate() {
        token = null;
    }

    private void issue() {
        TokenResponse res;
        try {
            res = client.post().uri("/oauth2/token")
                    .contentType(JSON_UTF8)
                    .body(Map.of("grant_type", "client_credentials", "appkey", appKey, "secretkey", secretKey))
                    .retrieve()
                    .body(TokenResponse.class);
        } catch (RestClientException e) {
            throw BusinessException.badGateway("키움 토큰 발급 실패: " + e.getMessage());
        }
        if (res == null || res.token() == null || (res.returnCode() != null && res.returnCode() != 0)) {
            throw BusinessException.badGateway("키움 토큰 발급 실패: " + (res == null ? "응답 없음" : res.returnMsg()));
        }
        token = res.token();
        expiresAt = res.expiresDt() != null
                ? LocalDateTime.parse(res.expiresDt(), EXPIRES)
                : LocalDateTime.now().plusHours(12);
    }
}
