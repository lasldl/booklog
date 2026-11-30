package com.kdt.booklog.book.service;

import com.kdt.booklog.book.client.KakaoBookClient;
import com.kdt.booklog.book.client.KakaoBookResponse.Document;
import com.kdt.booklog.book.domain.Book;
import com.kdt.booklog.book.exception.BookNotFoundException;
import com.kdt.booklog.book.repository.BookRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class BookService {

    private final BookRepository bookRepository;
    private final KakaoBookClient kakaoBookClient;

    @Transactional
    public Book getOrCreate(String isbn) {
        return bookRepository.findByIsbn(isbn)
                .orElseGet(() -> bookRepository.save(fetchFromKakao(isbn)));
    }

    private Book fetchFromKakao(String isbn) {
        Document document = kakaoBookClient.searchByIsbn(isbn).documents().stream()
                .filter(doc -> doc.isbn13().filter(isbn::equals).isPresent())
                .findFirst()
                .orElseThrow(() -> new BookNotFoundException(isbn));

        return new Book(
                isbn,
                document.title(),
                document.joinedAuthors(),
                document.publisher(),
                document.thumbnailOrNull(),
                document.publishedDate()
        );
    }
}