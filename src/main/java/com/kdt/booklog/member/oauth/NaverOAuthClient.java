package com.kdt.booklog.member.oauth;

import com.kdt.booklog.member.exception.SocialLoginFailedException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.function.Supplier;

@Slf4j
@Component
public class NaverOAuthClient {

    private static final String AUTHORIZE_URI = "https://nid.naver.com/oauth2.0/authorize";
    private static final String TOKEN_URI = "https://nid.naver.com/oauth2.0/token";
    private static final String PROFILE_URI = "https://openapi.naver.com/v1/nid/me";
    private static final String SUCCESS_CODE = "00";

    private final NaverProperties properties;
    private final RestClient restClient;

    public NaverOAuthClient(NaverProperties properties) {
        this.properties = properties;

        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(properties.connectTimeout());
        requestFactory.setReadTimeout(properties.readTimeout());
        this.restClient = RestClient.builder()
                .requestFactory(requestFactory)
                .build();
    }

    public String authorizeUrl(String state) {
        return UriComponentsBuilder.fromUriString(AUTHORIZE_URI)
                .queryParam("response_type", "code")
                .queryParam("client_id", properties.clientId())
                .queryParam("redirect_uri", properties.redirectUri())
                .queryParam("state", state)
                .encode()
                .build()
                .toUriString();
    }

    public String requestAccessToken(String code, String state) {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "authorization_code");
        form.add("client_id", properties.clientId());
        form.add("client_secret", properties.clientSecret());
        form.add("code", code);
        form.add("state", state);

        NaverTokenResponse response = call(() -> restClient.post()
                .uri(TOKEN_URI)
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(form)
                .retrieve()
                .body(NaverTokenResponse.class));

        // 네이버는 code가 틀려도 200 응답에 error 필드를 담아 보낸다.
        if (response == null || response.accessToken() == null) {
            log.warn("네이버 토큰 발급 실패: error={}, description={}",
                    response == null ? null : response.error(),
                    response == null ? null : response.errorDescription());
            throw new SocialLoginFailedException();
        }
        return response.accessToken();
    }

    public NaverProfileResponse.Profile requestProfile(String accessToken) {
        NaverProfileResponse response = call(() -> restClient.get()
                .uri(PROFILE_URI)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                .retrieve()
                .body(NaverProfileResponse.class));

        if (response == null || !SUCCESS_CODE.equals(response.resultcode())
                || response.response() == null || response.response().id() == null) {
            log.warn("네이버 프로필 조회 실패: resultcode={}, message={}",
                    response == null ? null : response.resultcode(),
                    response == null ? null : response.message());
            throw new SocialLoginFailedException();
        }
        return response.response();
    }

    private <T> T call(Supplier<T> request) {
        try {
            return request.get();
        } catch (RestClientException e) {
            log.warn("네이버 API 호출 실패: {}", e.getMessage());
            throw new SocialLoginFailedException();
        }
    }
}