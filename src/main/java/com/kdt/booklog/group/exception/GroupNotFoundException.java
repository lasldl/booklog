package com.kdt.booklog.group.exception;

import com.kdt.booklog.global.exception.BusinessException;
import org.springframework.http.HttpStatus;

public class GroupNotFoundException extends BusinessException {
    public GroupNotFoundException() {
        super(HttpStatus.NOT_FOUND, "GROUP_NOT_FOUND", "모임을 찾을 수 없습니다.");
    }
}