package com.kdt.booklog.book.dto;

import com.kdt.booklog.book.domain.Book;

import java.time.LocalDate;

public record BookResponse(
        Long id,
        String isbn,
        String title,
        String authors,
        String publisher,
        String thumbnailUrl,
        LocalDate publishedDate
) {
    public static BookResponse from(Book book) {
        return new BookResponse(
                book.getId(),
                book.getIsbn(),
                book.getTitle(),
                book.getAuthors(),
                book.getPublisher(),
                book.getThumbnailUrl(),
                book.getPublishedDate()
        );
    }
}