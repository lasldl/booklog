package com.kdt.booklog.member.exception;

import com.kdt.booklog.global.exception.BusinessException;
import org.springframework.http.HttpStatus;

public class LoginFailedException extends BusinessException {

    public LoginFailedException() {
        super(HttpStatus.UNAUTHORIZED, "LOGIN_FAILED", "아이디 또는 비밀번호가 올바르지 않습니다.");
    }
}