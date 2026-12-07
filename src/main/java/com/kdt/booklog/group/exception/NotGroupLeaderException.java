package com.kdt.booklog.group.exception;

import com.kdt.booklog.global.exception.BusinessException;
import org.springframework.http.HttpStatus;

public class NotGroupLeaderException extends BusinessException {
    public NotGroupLeaderException() {
        super(HttpStatus.FORBIDDEN, "NOT_GROUP_LEADER", "모임장만 할 수 있는 작업입니다.");
    }
}