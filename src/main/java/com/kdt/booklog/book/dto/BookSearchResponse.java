package com.kdt.booklog.book.dto;

import java.time.LocalDate;
import java.util.List;

public record BookSearchResponse(List<BookItem> books, boolean isEnd, int totalCount) {

    public record BookItem(
            String isbn,          // 13자리만
            String title,
            List<String> authors,
            String publisher,
            String thumbnailUrl,
            LocalDate publishedDate
    ) {}
}