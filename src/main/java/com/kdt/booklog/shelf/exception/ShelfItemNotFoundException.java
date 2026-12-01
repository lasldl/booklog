package com.kdt.booklog.shelf.exception;

import com.kdt.booklog.global.exception.BusinessException;
import org.springframework.http.HttpStatus;

public class ShelfItemNotFoundException extends BusinessException {

    public ShelfItemNotFoundException() {
        super(HttpStatus.NOT_FOUND, "SHELF_ITEM_NOT_FOUND", "서재 항목을 찾을 수 없습니다.");
    }
}