package com.kdt.booklog.board.exception;

import com.kdt.booklog.global.exception.BusinessException;
import org.springframework.http.HttpStatus;

public class NotAuthorException extends BusinessException {
    public NotAuthorException() {
        super(HttpStatus.FORBIDDEN, "NOT_AUTHOR", "작성자만 할 수 있는 작업입니다.");
    }
}