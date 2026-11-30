package com.kdt.booklog.book.client;

import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class KakaoBookClient {

    private static final String SEARCH_PATH = "/v3/search/book";

    private final RestClient restClient;

    public KakaoBookClient(KakaoProperties properties) {
        this.restClient = RestClient.builder()
                .baseUrl(properties.baseUrl())
                .defaultHeader(HttpHeaders.AUTHORIZATION, "KakaoAK " + properties.restKey())
                .build();
    }

    public KakaoBookResponse search(String query, int page, int size) {
        return restClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path(SEARCH_PATH)
                        .queryParam("query", query)
                        .queryParam("page", page)
                        .queryParam("size", size)
                        .build())
                .retrieve()
                .body(KakaoBookResponse.class);
    }

    public KakaoBookResponse searchByIsbn(String isbn) {
        return restClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path(SEARCH_PATH)
                        .queryParam("query", isbn)
                        .queryParam("target", "isbn")
                        .build())
                .retrieve()
                .body(KakaoBookResponse.class);
    }
}