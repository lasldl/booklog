package com.kdt.booklog.book.client;

import com.kdt.booklog.book.exception.ExternalBookApiException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.function.Supplier;

@Slf4j
@Component
public class KakaoBookClient {

    private static final String SEARCH_PATH = "/v3/search/book";

    private final RestClient restClient;

    public KakaoBookClient(RestClient kakaoRestClient) {
        this.restClient = kakaoRestClient;
    }

    public KakaoBookResponse search(String query, int page, int size) {
        return call(() -> restClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path(SEARCH_PATH)
                        .queryParam("query", query)
                        .queryParam("page", page)
                        .queryParam("size", size)
                        .build())
                .retrieve()
                .body(KakaoBookResponse.class));
    }

    public KakaoBookResponse searchByIsbn(String isbn) {
        return call(() -> restClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path(SEARCH_PATH)
                        .queryParam("query", isbn)
                        .queryParam("target", "isbn")
                        .build())
                .retrieve()
                .body(KakaoBookResponse.class));
    }

    private KakaoBookResponse call(Supplier<KakaoBookResponse> request) {
        try {
            KakaoBookResponse response = request.get();
            if (response == null || response.documents() == null || response.meta() == null) {
                log.warn("카카오 책 검색 응답이 비어 있습니다.");
                throw new ExternalBookApiException();
            }
            return response;
        } catch (RestClientException e) {
            log.warn("카카오 책 검색 호출 실패: {}", e.getMessage());
            throw new ExternalBookApiException();
        }
    }
}