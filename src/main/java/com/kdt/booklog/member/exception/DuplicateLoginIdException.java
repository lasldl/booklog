package com.kdt.booklog.member.exception;

import com.kdt.booklog.global.exception.BusinessException;
import org.springframework.http.HttpStatus;

public class DuplicateLoginIdException extends BusinessException {

    public DuplicateLoginIdException() {
        super(HttpStatus.CONFLICT, "DUPLICATE_LOGIN_ID", "이미 사용 중인 아이디입니다.");
    }
}