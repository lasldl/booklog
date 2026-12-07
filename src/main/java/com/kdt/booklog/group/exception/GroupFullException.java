package com.kdt.booklog.group.exception;

import com.kdt.booklog.global.exception.BusinessException;
import org.springframework.http.HttpStatus;

public class GroupFullException extends BusinessException {
    public GroupFullException() {
        super(HttpStatus.CONFLICT, "GROUP_FULL", "모임 정원이 가득 찼습니다.");
    }
}