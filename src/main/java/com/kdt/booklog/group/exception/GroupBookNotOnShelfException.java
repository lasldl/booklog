package com.kdt.booklog.group.exception;

import com.kdt.booklog.global.exception.BusinessException;
import org.springframework.http.HttpStatus;

public class GroupBookNotOnShelfException extends BusinessException {
    public GroupBookNotOnShelfException() {
        super(HttpStatus.BAD_REQUEST, "BOOK_NOT_ON_SHELF", "서재에 담은 책으로만 모임을 만들 수 있습니다.");
    }
}