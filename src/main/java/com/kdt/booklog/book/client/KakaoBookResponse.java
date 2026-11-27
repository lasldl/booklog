package com.kdt.booklog.book.client;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

public record KakaoBookResponse(List<Document> documents, Meta meta) {

    public record Document(
            String title,
            List<String> authors,
            String publisher,
            String isbn,
            String thumbnail,
            String datetime
    ) {}

    public record Meta(
            @JsonProperty("is_end") boolean isEnd,
            @JsonProperty("total_count") int totalCount
    ) {}
}