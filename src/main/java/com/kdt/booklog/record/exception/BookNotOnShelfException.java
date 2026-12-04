package com.kdt.booklog.record.exception;

import com.kdt.booklog.global.exception.BusinessException;
import org.springframework.http.HttpStatus;

public class BookNotOnShelfException extends BusinessException {

    public BookNotOnShelfException() {
        super(HttpStatus.BAD_REQUEST, "BOOK_NOT_ON_SHELF", "서재에 담은 책에만 기록을 남길 수 있습니다.");
    }
}