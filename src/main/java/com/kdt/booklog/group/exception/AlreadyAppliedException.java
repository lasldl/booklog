package com.kdt.booklog.group.exception;

import com.kdt.booklog.global.exception.BusinessException;
import org.springframework.http.HttpStatus;

public class AlreadyAppliedException extends BusinessException {
    public AlreadyAppliedException() {
        super(HttpStatus.CONFLICT, "ALREADY_APPLIED", "이미 신청했거나 참가 중인 모임입니다.");
    }
}