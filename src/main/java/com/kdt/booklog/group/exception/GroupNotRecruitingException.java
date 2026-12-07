package com.kdt.booklog.group.exception;

import com.kdt.booklog.global.exception.BusinessException;
import org.springframework.http.HttpStatus;

public class GroupNotRecruitingException extends BusinessException {
    public GroupNotRecruitingException() {
        super(HttpStatus.CONFLICT, "GROUP_CLOSED", "모집이 마감된 모임입니다.");
    }
}