package com.kdt.booklog.book.client;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.kdt.booklog.book.support.IsbnParser;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Optional;

public record KakaoBookResponse(List<Document> documents, Meta meta) {

    public record Document(
            String title,
            List<String> authors,
            String publisher,
            String isbn,
            String thumbnail,
            String datetime
    ) {

        public Optional<String> isbn13() {
            return IsbnParser.extractIsbn13(isbn);
        }

        public String joinedAuthors() {
            return (authors == null || authors.isEmpty()) ? null : String.join(", ", authors);
        }

        public String thumbnailOrNull() {
            return (thumbnail == null || thumbnail.isBlank()) ? null : thumbnail;
        }

        public LocalDate publishedDate() {
            if (datetime == null || datetime.isBlank()) {
                return null;
            }
            try {
                return OffsetDateTime.parse(datetime).toLocalDate();
            } catch (DateTimeParseException e) {
                return null;
            }
        }
    }

    public record Meta(
            @JsonProperty("is_end") boolean isEnd,
            @JsonProperty("total_count") int totalCount
    ) {}
}