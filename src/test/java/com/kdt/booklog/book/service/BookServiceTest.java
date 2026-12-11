package com.kdt.booklog.book.service;

import com.kdt.booklog.book.client.KakaoBookClient;
import com.kdt.booklog.book.client.KakaoBookResponse;
import com.kdt.booklog.book.client.KakaoBookResponse.Document;
import com.kdt.booklog.book.client.KakaoBookResponse.Meta;
import com.kdt.booklog.book.domain.Book;
import com.kdt.booklog.book.exception.BookNotFoundException;
import com.kdt.booklog.book.repository.BookRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class BookServiceTest {

    private static final String ISBN = "9788979149715";

    @Mock
    private BookRepository bookRepository;

    @Mock
    private KakaoBookClient kakaoBookClient;

    @InjectMocks
    private BookService bookService;

    @Test
    void DB에_있는_책은_카카오를_호출하지_않고_반환한다() {
        Book saved = new Book(ISBN, "리팩토링", "마틴 파울러", "한빛미디어", null, null);
        given(bookRepository.findByIsbn(ISBN)).willReturn(Optional.of(saved));

        Book result = bookService.getOrCreate(ISBN);

        assertThat(result).isSameAs(saved);
        verifyNoInteractions(kakaoBookClient);
    }

    @Test
    void DB에_없는_책은_카카오에서_조회해_저장한다() {
        given(bookRepository.findByIsbn(ISBN)).willReturn(Optional.empty());
        given(kakaoBookClient.searchByIsbn(ISBN)).willReturn(kakaoResponse());
        given(bookRepository.save(any(Book.class))).willAnswer(invocation -> invocation.getArgument(0));

        Book result = bookService.getOrCreate(ISBN);

        assertThat(result.getIsbn()).isEqualTo(ISBN);
        assertThat(result.getAuthors()).isEqualTo("마틴 파울러");
        assertThat(result.getThumbnailUrl()).isNull();
        assertThat(result.getPublishedDate()).isEqualTo(LocalDate.of(2012, 11, 9));
        verify(bookRepository).save(any(Book.class));
    }

    @Test
    void 저장하는_사이_다른_요청이_먼저_저장했다면_그_책을_반환한다() {
        Book savedByOther = new Book(ISBN, "리팩토링", "마틴 파울러", "한빛미디어", null, null);
        given(bookRepository.findByIsbn(ISBN))
                .willReturn(Optional.empty())
                .willReturn(Optional.of(savedByOther));
        given(kakaoBookClient.searchByIsbn(ISBN)).willReturn(kakaoResponse());
        given(bookRepository.save(any(Book.class)))
                .willThrow(new DataIntegrityViolationException("Duplicate entry for isbn"));

        Book result = bookService.getOrCreate(ISBN);

        assertThat(result).isSameAs(savedByOther);
    }

    @Test
    void 카카오에도_없는_ISBN이면_예외가_발생하고_저장하지_않는다() {
        given(bookRepository.findByIsbn(ISBN)).willReturn(Optional.empty());
        given(kakaoBookClient.searchByIsbn(ISBN))
                .willReturn(new KakaoBookResponse(List.of(), new Meta(true, 0)));

        assertThatThrownBy(() -> bookService.getOrCreate(ISBN))
                .isInstanceOf(BookNotFoundException.class);
        verify(bookRepository, never()).save(any());
    }

    private KakaoBookResponse kakaoResponse() {
        return new KakaoBookResponse(
                List.of(new Document(
                        "리팩토링",
                        List.of("마틴 파울러"),
                        "한빛미디어",
                        "8979149719 " + ISBN,
                        "",
                        "2012-11-09T00:00:00.000+09:00")),
                new Meta(true, 1));
    }
}