package com.kdt.booklog.record.exception;

import com.kdt.booklog.global.exception.BusinessException;
import org.springframework.http.HttpStatus;

public class CannotLikeOwnRecordException extends BusinessException {
    public CannotLikeOwnRecordException() {
        super(HttpStatus.FORBIDDEN, "CANNOT_LIKE_OWN_RECORD", "내 기록에는 좋아요를 누를 수 없습니다.");
    }
}