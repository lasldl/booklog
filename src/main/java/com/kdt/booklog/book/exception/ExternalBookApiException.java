package com.kdt.booklog.book.exception;

import com.kdt.booklog.global.exception.BusinessException;
import org.springframework.http.HttpStatus;

public class ExternalBookApiException extends BusinessException {

    public ExternalBookApiException() {
        super(HttpStatus.SERVICE_UNAVAILABLE, "BOOK_API_UNAVAILABLE",
                "책 정보를 가져오지 못했습니다. 잠시 후 다시 시도해 주세요.");
    }
}