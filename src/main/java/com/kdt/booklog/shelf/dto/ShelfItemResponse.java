package com.kdt.booklog.shelf.dto;

import com.kdt.booklog.book.domain.Book;
import com.kdt.booklog.shelf.domain.ReadingStatus;
import com.kdt.booklog.shelf.domain.ShelfItem;

import java.time.LocalDate;

public record ShelfItemResponse(
        Long id,
        ReadingStatus status,
        LocalDate startedAt,
        LocalDate finishedAt,
        BookInfo book
) {

    public record BookInfo(
            Long id,
            String isbn,
            String title,
            String authors,
            String publisher,
            String thumbnailUrl
    ) {
        static BookInfo from(Book book) {
            return new BookInfo(
                    book.getId(),
                    book.getIsbn(),
                    book.getTitle(),
                    book.getAuthors(),
                    book.getPublisher(),
                    book.getThumbnailUrl()
            );
        }
    }

    public static ShelfItemResponse from(ShelfItem item) {
        return new ShelfItemResponse(
                item.getId(),
                item.getStatus(),
                item.getStartedAt(),
                item.getFinishedAt(),
                BookInfo.from(item.getBook())
        );
    }
}