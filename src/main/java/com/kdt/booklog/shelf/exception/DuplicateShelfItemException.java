package com.kdt.booklog.shelf.exception;

import com.kdt.booklog.global.exception.BusinessException;
import org.springframework.http.HttpStatus;

public class DuplicateShelfItemException extends BusinessException {

    public DuplicateShelfItemException() {
        super(HttpStatus.CONFLICT, "ALREADY_ON_SHELF", "이미 서재에 담긴 책입니다.");
    }
}