package com.kdt.booklog.book.service;

import com.kdt.booklog.book.client.KakaoBookClient;
import com.kdt.booklog.book.client.KakaoBookResponse.Document;
import com.kdt.booklog.book.domain.Book;
import com.kdt.booklog.book.dto.BookResponse;
import com.kdt.booklog.book.exception.BookNotFoundException;
import com.kdt.booklog.book.repository.BookRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class BookService {

    private final BookRepository bookRepository;
    private final KakaoBookClient kakaoBookClient;

    /**
     * 트랜잭션을 걸지 않는다. 카카오 API를 기다리는 동안 DB 커넥션을 붙잡지 않기 위해서다.
     * 조회와 저장은 각각 리포지토리 메서드의 짧은 트랜잭션 안에서 실행된다.
     */
    public Book getOrCreate(String isbn) {
        return bookRepository.findByIsbn(isbn)
                .orElseGet(() -> saveNewBook(fetchFromKakao(isbn)));
    }

    /**
     * 검색 결과(카카오 데이터, ISBN만 있음)를 상세 화면에서 열 수 있도록 우리 DB의 책으로 바꾼다.
     * getOrCreate와 같은 이유로 트랜잭션을 걸지 않는다.
     */
    public BookResponse resolve(String isbn) {
        return BookResponse.from(getOrCreate(isbn));
    }

    @Transactional(readOnly = true)
    public BookResponse getBook(Long bookId) {
        Book book = bookRepository.findById(bookId)
                .orElseThrow(() -> new BookNotFoundException(bookId));
        return BookResponse.from(book);
    }

    private Book saveNewBook(Book book) {
        try {
            return bookRepository.save(book);
        } catch (DataIntegrityViolationException e) {
            return bookRepository.findByIsbn(book.getIsbn())
                    .orElseThrow(() -> e);
        }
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