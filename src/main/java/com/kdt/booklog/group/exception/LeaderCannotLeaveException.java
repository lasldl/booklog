package com.kdt.booklog.group.exception;

import com.kdt.booklog.global.exception.BusinessException;
import org.springframework.http.HttpStatus;

public class LeaderCannotLeaveException extends BusinessException {
    public LeaderCannotLeaveException() {
        super(HttpStatus.CONFLICT, "LEADER_CANNOT_LEAVE", "모임장은 모임을 떠날 수 없습니다. 모임을 해산해 주세요.");
    }
}