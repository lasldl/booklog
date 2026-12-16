package com.kdt.booklog.group.exception;

import com.kdt.booklog.global.exception.BusinessException;
import org.springframework.http.HttpStatus;

public class KickedFromGroupException extends BusinessException {
    public KickedFromGroupException() {
        super(HttpStatus.FORBIDDEN, "KICKED_FROM_GROUP", "모임장에 의해 내보내진 모임에는 다시 신청할 수 없습니다.");
    }
}