package com.kdt.booklog.book.exception;

import com.kdt.booklog.global.exception.BusinessException;
import org.springframework.http.HttpStatus;

public class BookNotFoundException extends BusinessException {

    public BookNotFoundException(String isbn) {
        super(HttpStatus.NOT_FOUND, "BOOK_NOT_FOUND",
                "ISBN에 해당하는 책을 찾을 수 없습니다: " + isbn);
    }

    public BookNotFoundException(Long bookId) {
        super(HttpStatus.NOT_FOUND, "BOOK_NOT_FOUND",
                "책을 찾을 수 없습니다: id=" + bookId);
    }
}