package com.kdt.booklog.member.exception;

import com.kdt.booklog.global.exception.BusinessException;
import org.springframework.http.HttpStatus;

public class SocialLoginFailedException extends BusinessException {

    public SocialLoginFailedException() {
        super(HttpStatus.UNAUTHORIZED, "SOCIAL_LOGIN_FAILED", "네이버 로그인에 실패했습니다. 다시 시도해 주세요.");
    }
}