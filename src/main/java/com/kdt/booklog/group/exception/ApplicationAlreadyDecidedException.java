package com.kdt.booklog.group.exception;

import com.kdt.booklog.global.exception.BusinessException;
import org.springframework.http.HttpStatus;

public class ApplicationAlreadyDecidedException extends BusinessException {
    public ApplicationAlreadyDecidedException() {
        super(HttpStatus.CONFLICT, "APPLICATION_ALREADY_DECIDED", "이미 처리된 신청입니다.");
    }
}