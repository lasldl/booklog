package com.kdt.booklog.book.service;

import com.kdt.booklog.book.client.KakaoBookClient;
import com.kdt.booklog.book.client.KakaoBookResponse;
import com.kdt.booklog.book.client.KakaoBookResponse.Document;
import com.kdt.booklog.book.dto.BookSearchResponse;
import com.kdt.booklog.book.dto.BookSearchResponse.BookItem;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class BookSearchService {

    private final KakaoBookClient kakaoBookClient;

    public BookSearchResponse search(String query, int page, int size) {
        KakaoBookResponse response = kakaoBookClient.search(query, page, size);

        List<BookItem> books = response.documents().stream()
                .map(this::toBookItem)
                .flatMap(Optional::stream)
                .toList();

        return new BookSearchResponse(
                books,
                response.meta().isEnd(),
                response.meta().totalCount()
        );
    }

    private Optional<BookItem> toBookItem(Document document) {
        return document.isbn13()
                .map(isbn -> new BookItem(
                        isbn,
                        document.title(),
                        document.authors(),
                        document.publisher(),
                        document.thumbnailOrNull(),
                        document.publishedDate()
                ));
    }
}