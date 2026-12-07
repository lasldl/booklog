package com.kdt.booklog.group.exception;

import com.kdt.booklog.global.exception.BusinessException;
import org.springframework.http.HttpStatus;

public class ApplicationNotFoundException extends BusinessException {
    public ApplicationNotFoundException() {
        super(HttpStatus.NOT_FOUND, "APPLICATION_NOT_FOUND", "참가 신청을 찾을 수 없습니다.");
    }
}