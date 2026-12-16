package com.kdt.booklog.board.exception;

import com.kdt.booklog.global.exception.BusinessException;
import org.springframework.http.HttpStatus;

public class PostNotPinnableException extends BusinessException {
    public PostNotPinnableException() {
        super(HttpStatus.CONFLICT, "POST_NOT_PINNABLE", "공지 글만 고정할 수 있습니다.");
    }
}