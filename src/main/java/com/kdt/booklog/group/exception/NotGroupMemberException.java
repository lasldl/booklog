package com.kdt.booklog.group.exception;

import com.kdt.booklog.global.exception.BusinessException;
import org.springframework.http.HttpStatus;

public class NotGroupMemberException extends BusinessException {
    public NotGroupMemberException() {
        super(HttpStatus.FORBIDDEN, "NOT_GROUP_MEMBER", "모임에 참여 중인 멤버가 아닙니다.");
    }
}