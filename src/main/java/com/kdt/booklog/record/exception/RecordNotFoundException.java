package com.kdt.booklog.record.exception;

import com.kdt.booklog.global.exception.BusinessException;
import org.springframework.http.HttpStatus;

public class RecordNotFoundException extends BusinessException {

    public RecordNotFoundException() {
        super(HttpStatus.NOT_FOUND, "RECORD_NOT_FOUND", "기록을 찾을 수 없습니다.");
    }
}